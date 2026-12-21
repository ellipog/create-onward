#ifdef OIT
// Matches minecraft:oit.glsl, with samplers in place of input attachments.
const float OIT_FULLY_OPAQUE_ALPHA = 0.99;

float deviceToLinearDepth(float deviceDepth) {
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    deviceDepth = (deviceDepth - 0.5) * 2.0;
    #endif
    return flw_projection[3][2] / (deviceDepth + flw_projection[2][2]);
}

float toAbsorbance(float transmittance) {
    return clamp(-log(max(transmittance, 0.0001)), 0, 4.0);
}

float toTransmittance(float absorbance) {
    return clamp(exp(-absorbance), 0.0001, 1.0);
}

#if defined(OIT_TRANSMITTANCE) || defined(OIT_ACCUMULATE)

uniform sampler2D _flw_depthRange;

const float OIT_HIGH_PRECISION_DEPTH_THRESHOLD = 10.0;
const int OIT_LOW_PRECISION_DEPTH_BINS = 2;

float normalizeDepth(float fragmentDeviceDepth) {
    vec4 depthBoundsSample = texelFetch(_flw_depthRange, ivec2(gl_FragCoord.xy), 0);
    float closestBoundLinearDepthNegated = depthBoundsSample.r;
    float closestBoundLinearDepth = -closestBoundLinearDepthNegated;
    float furthestBoundLinearDepth = depthBoundsSample.g;

    float fragmentLinearDepth = deviceToLinearDepth(fragmentDeviceDepth);
    float range = max(furthestBoundLinearDepth - closestBoundLinearDepth, 0.0001);
    float depthWithinBounds = clamp(fragmentLinearDepth - closestBoundLinearDepth, 0.0, range);

    const float depthFractionWithHighPrecision = float(OIT_NUMBER_OF_DEPTH_BINS - OIT_LOW_PRECISION_DEPTH_BINS) / float(OIT_NUMBER_OF_DEPTH_BINS);
    float depthWithHighPrecision = depthFractionWithHighPrecision * range;

    if (depthWithHighPrecision <= OIT_HIGH_PRECISION_DEPTH_THRESHOLD) {
        return depthWithinBounds / range;
    } else if (depthWithinBounds <= OIT_HIGH_PRECISION_DEPTH_THRESHOLD) {
        return (depthWithinBounds / OIT_HIGH_PRECISION_DEPTH_THRESHOLD) * depthFractionWithHighPrecision;
    } else {
        return depthFractionWithHighPrecision + ((depthWithinBounds - OIT_HIGH_PRECISION_DEPTH_THRESHOLD) / (range - OIT_HIGH_PRECISION_DEPTH_THRESHOLD)) * (1.0 - depthFractionWithHighPrecision);
    }
}

#endif

#if defined(OIT_DEPTH_BOUNDS)

layout (location = 0) out vec4 _flw_depthRange_out;

void calculateDepthBounds(float fragmentDeviceDepth, float alpha) {
    float fragmentLinearDepth = deviceToLinearDepth(fragmentDeviceDepth);
    float opaqueFragmentDeviceDepth = alpha > OIT_FULLY_OPAQUE_ALPHA ? fragmentDeviceDepth : 0.0;
    _flw_depthRange_out = vec4(-fragmentLinearDepth, fragmentLinearDepth, fragmentDeviceDepth, opaqueFragmentDeviceDepth);
}

#elif defined(OIT_TRANSMITTANCE)

layout (location = 0) out vec4 _flw_bins_out[OIT_TRANSMITTANCE_TARGET_COUNT];

void addTransmittance(float transmittance, float deviceDepth) {
    float absorbance = toAbsorbance(transmittance);

    float depthBinIndexF = normalizeDepth(deviceDepth) * float(OIT_NUMBER_OF_DEPTH_BINS - 1);
    int depthBinIndex = int(floor(depthBinIndexF));

    float absorbanceInThisBin = absorbance * (1.0 - fract(depthBinIndexF));

    for (int attachmentIndex = 0; attachmentIndex < OIT_TRANSMITTANCE_TARGET_COUNT; attachmentIndex++) {
        for (int i = 0; i < 4; i++) {
            int outputDepthBinIndex = attachmentIndex * 4 + i;
            _flw_bins_out[attachmentIndex][i] = outputDepthBinIndex > depthBinIndex
            ? absorbance
            : (outputDepthBinIndex == depthBinIndex ? absorbanceInThisBin : 0.0);
        }
    }
    #ifdef RENDERPEARL_EXPLICIT_DEPTH_INVARIANCE
    gl_FragDepth = deviceDepth;
    #endif
}

#elif defined(OIT_ACCUMULATE)

uniform sampler2D _flw_bins[OIT_TRANSMITTANCE_TARGET_COUNT];

layout (location = 0) out vec4 _flw_accumulate;

float sampleAbsorbance(float bins[OIT_NUMBER_OF_DEPTH_BINS], float originalDepth, float currentAbsorbance) {
    float totalAbsorbance = bins[OIT_NUMBER_OF_DEPTH_BINS - 1];
    if (totalAbsorbance == 0) {
        return 0.0;
    }

    float depthMeasuredInBins = originalDepth * (OIT_NUMBER_OF_DEPTH_BINS - 1);
    float depthWithinBin = fract(depthMeasuredInBins);

    int indexB = clamp(int(floor(depthMeasuredInBins)), 0, OIT_NUMBER_OF_DEPTH_BINS - 1);
    bool shouldSampleA = indexB >= 1;
    int indexA = shouldSampleA ? (indexB - 1) : indexB;

    float sampleB = bins[indexB] - currentAbsorbance * (1.0 - depthWithinBin);
    float sampleA = shouldSampleA ? bins[indexA] : 0.0;

    float lerpAlpha = depthMeasuredInBins >= OIT_NUMBER_OF_DEPTH_BINS ? 1.0 : depthWithinBin;

    return mix(sampleA, sampleB, lerpAlpha);
}

float sampleTransmittance(float depth, float currentTransmittance) {
    ivec2 pos = ivec2(gl_FragCoord.xy);
    vec4 binsSamples[OIT_TRANSMITTANCE_TARGET_COUNT];
    // GLSL 3.30 only allows constant indices into sampler arrays.
    binsSamples[0] = texelFetch(_flw_bins[0], pos, 0);
    #if OIT_TRANSMITTANCE_TARGET_COUNT > 1
    binsSamples[1] = texelFetch(_flw_bins[1], pos, 0);
    #endif
    #if OIT_TRANSMITTANCE_TARGET_COUNT > 2
    binsSamples[2] = texelFetch(_flw_bins[2], pos, 0);
    #endif
    #if OIT_TRANSMITTANCE_TARGET_COUNT > 3
    binsSamples[3] = texelFetch(_flw_bins[3], pos, 0);
    #endif

    float bins[OIT_NUMBER_OF_DEPTH_BINS];
    for (int i = 0; i < OIT_TRANSMITTANCE_TARGET_COUNT; i++) {
        for (int j = 0; j < 4; j++) {
            bins[i * 4 + j] = binsSamples[i][j];
        }
    }
    return toTransmittance(sampleAbsorbance(bins, depth, toAbsorbance(currentTransmittance)));
}

vec4 sampleColorForAccumulation(vec4 color) {
    #ifdef OIT_ADDITIVE
    float transmittance = 1.0;
    float accumAlpha = 0.0;
    #else
    float transmittance = 1.0 - color.a;
    float accumAlpha = color.a;
    #endif
    #ifdef RENDERPEARL_EXPLICIT_DEPTH_INVARIANCE
    gl_FragDepth = gl_FragCoord.z;
    #endif
    float sampledTransmittance = sampleTransmittance(normalizeDepth(gl_FragCoord.z), transmittance);
    return vec4(color.rgb * color.a, accumAlpha) * sampledTransmittance;
}

#endif

#ifdef OIT_ALPHA_ONLY
void executeAlphaOnlyPhase(float deviceDepth, float alpha) {
    #ifdef OIT_DEPTH_BOUNDS
    if (alpha < 0.01) {
        discard;
    }
    calculateDepthBounds(deviceDepth, alpha);
    #elif defined(OIT_ADDITIVE)
    discard;
    #elif defined(OIT_TRANSMITTANCE)
    addTransmittance(1.0 - alpha, deviceDepth);
    #endif
}
#endif
#endif
