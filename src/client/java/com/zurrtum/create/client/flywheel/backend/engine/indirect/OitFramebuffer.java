package com.zurrtum.create.client.flywheel.backend.engine.indirect;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.zurrtum.create.client.flywheel.backend.NoiseTextures;
import com.zurrtum.create.client.flywheel.backend.Samplers;
import com.zurrtum.create.client.flywheel.backend.compile.OitPrograms;
import com.zurrtum.create.client.flywheel.backend.engine.TextureBinder;
import com.zurrtum.create.client.flywheel.backend.gl.GlCompat;
import com.zurrtum.create.client.flywheel.backend.gl.GlContext;
import com.zurrtum.create.client.flywheel.backend.gl.GlTextureUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.lwjgl.opengl.*;

import java.util.List;

public class OitFramebuffer {
    public static final float[] CLEAR_TO_ZERO = {0, 0, 0, 0};
    public static final int[] DEPTH_RANGE_DRAW_BUFFERS = {GL46.GL_COLOR_ATTACHMENT0};
    public static final int[] RENDER_TRANSMITTANCE_DRAW_BUFFERS = {
        GL46.GL_COLOR_ATTACHMENT1, GL46.GL_COLOR_ATTACHMENT2, GL46.GL_COLOR_ATTACHMENT3, GL46.GL_COLOR_ATTACHMENT4
    };
    public static final int[] ACCUMULATE_DRAW_BUFFERS = {GL46.GL_COLOR_ATTACHMENT5};
    public static final int[] DEPTH_ONLY_DRAW_BUFFERS = {};

    private final OitPrograms programs;
    private final int vao;

    public int fbo = -1;
    public int depthBounds = -1;
    public int coefficients = -1;
    public int accumulate = -1;

    private int lastWidth = -1;
    private int lastHeight = -1;

    public OitFramebuffer(OitPrograms programs) {
        this.programs = programs;
        if (GlCompat.SUPPORTS_DSA) {
            vao = GL46.glCreateVertexArrays();
        } else {
            vao = GL32.glGenVertexArrays();
        }
    }

    /**
     * Set up the framebuffer.
     */
    public void prepare() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();

        maybeResizeFBO(renderTarget.width, renderTarget.height);

        Samplers.COEFFICIENTS.makeActive();
        // Bind zero to render system to make sure we clear their internal state
        GlContext.state()._bindTexture(0);
        GL32.glBindTexture(GL32.GL_TEXTURE_2D_ARRAY, coefficients);

        Samplers.DEPTH_RANGE.makeActive();
        GlContext.state()._bindTexture(depthBounds);

        TextureBinder.setupTexture(
            Samplers.NOISE,
            NoiseTextures.BLUE_NOISE.textureView(),
            NoiseTextures.BLUE_NOISE.sampler()
        );

        GlContext.state()._glBindFramebuffer(GL32.GL_FRAMEBUFFER, fbo);
        GL32.glFramebufferTexture(
            GL32.GL_FRAMEBUFFER,
            GL32.GL_DEPTH_ATTACHMENT,
            GlContext.textureId(renderTarget.getDepthTexture()),
            0
        );
    }

    /**
     * Render out the min and max depth per fragment.
     */
    public void depthRange() {
        // No depth writes, but we'll still use the depth test.
        GlContext.state()._depthMask(false);
        GlContext.state()._colorMask(ColorTargetState.WRITE_ALL);
        GlContext.state()._enableBlend(0);
        GlContext.state()._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
        GlContext.state()._blendEquationSeparate(GlConst.GL_MAX, GlConst.GL_MAX);

        var far = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.depthFar;

        if (GlCompat.SUPPORTS_DSA) {
            GL46.glNamedFramebufferDrawBuffers(fbo, DEPTH_RANGE_DRAW_BUFFERS);
            GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 0, new float[]{-far, -far, 0, 0});
        } else {
            GL32.glDrawBuffers(DEPTH_RANGE_DRAW_BUFFERS);
            GL11.glClearColor(-far, -far, 0, 0);
            GlStateManager._clear(GL32.GL_COLOR_BUFFER_BIT);
        }
    }

    public static void vanillaDepthRange() {
        GlContext.state()._depthMask(false);
        GlContext.state()._enableBlend(0);
        GlContext.state()._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
        GlContext.state()._blendEquationSeparate(GlConst.GL_MAX, GlConst.GL_MAX);
    }

    /**
     * Generate the coefficients to the transmittance function.
     */
    public void renderTransmittance() {
        // No depth writes, but we'll still use the depth test
        GlContext.state()._depthMask(false);
        GlContext.state()._colorMask(ColorTargetState.WRITE_ALL);
        GlContext.state()._enableBlend(0);
        GlContext.state()._enableBlend(1);
        GlContext.state()._enableBlend(2);
        GlContext.state()._enableBlend(3);
        GlContext.state()._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
        GlContext.state()._blendEquationSeparate(GlConst.GL_FUNC_ADD, GlConst.GL_FUNC_ADD);

        if (GlCompat.SUPPORTS_DSA) {
            GL46.glNamedFramebufferDrawBuffers(fbo, RENDER_TRANSMITTANCE_DRAW_BUFFERS);

            GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 0, CLEAR_TO_ZERO);
            GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 1, CLEAR_TO_ZERO);
            GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 2, CLEAR_TO_ZERO);
            GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 3, CLEAR_TO_ZERO);
        } else {
            GL32.glDrawBuffers(RENDER_TRANSMITTANCE_DRAW_BUFFERS);
            GL11.glClearColor(0, 0, 0, 0);
            GlStateManager._clear(GL32.GL_COLOR_BUFFER_BIT);
        }
    }

    public static void vanillaTransmittance(GpuTextureView depthBoundsCulledTargetView) {
        GlContext.state()._depthMask(false);
        GlContext.state()._enableBlend(0);
        for (int i = 1; i < LevelRenderer.OIT_TRANSMITTANCE_TARGET_COUNT; i++) {
            GlContext.state()._enableBlend(i);
        }
        GlContext.state()._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
        GlContext.state()._blendEquationSeparate(GlConst.GL_FUNC_ADD, GlConst.GL_FUNC_ADD);
        GpuSampler nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        TextureBinder.setupTexture(Samplers.DEPTH_RANGE, depthBoundsCulledTargetView, nearestSampler);
    }

    /**
     * If any fragment has its transmittance fall off to zero, search the transmittance
     * function to determine at what depth that occurs and write out to the depth buffer.
     */
    public void renderDepthFromTransmittance() {
        // Only write to depth, not color.
        GlContext.state()._depthMask(true);
        GlContext.state()._colorMask(ColorTargetState.WRITE_NONE);
        GlContext.state()._disableBlend(0);
        GlContext.state()._depthFunc(GL32.GL_ALWAYS);

        if (GlCompat.SUPPORTS_DSA) {
            GL46.glNamedFramebufferDrawBuffers(fbo, DEPTH_ONLY_DRAW_BUFFERS);
        } else {
            GL32.glDrawBuffers(DEPTH_ONLY_DRAW_BUFFERS);
        }

        programs.getOitDepthProgram().bind();

        drawFullscreenQuad();
    }

    /**
     * Sample the transmittance function and accumulate.
     */
    public void accumulate() {
        // No depth writes, but we'll still use the depth test
        GlContext.state()._depthMask(false);
        GlContext.state()._colorMask(ColorTargetState.WRITE_ALL);
        GlContext.state()._enableBlend(0);
        GlContext.state()._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
        GlContext.state()._blendEquationSeparate(GlConst.GL_FUNC_ADD, GlConst.GL_FUNC_ADD);

        if (GlCompat.SUPPORTS_DSA) {
            GL46.glNamedFramebufferDrawBuffers(fbo, ACCUMULATE_DRAW_BUFFERS);

            GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 0, CLEAR_TO_ZERO);
        } else {
            GL32.glDrawBuffers(ACCUMULATE_DRAW_BUFFERS);
            GL11.glClearColor(0, 0, 0, 0);
            GlStateManager._clear(GL32.GL_COLOR_BUFFER_BIT);
        }
    }

    public static void vanillaAccumulate(
        GpuTextureView depthBoundsCulledTargetView,
        GpuTextureView[] transmittanceTargetViews
    ) {
        GlContext.state()._depthMask(false);
        GlContext.state()._enableBlend(0);
        GlContext.state()._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
        GlContext.state()._blendEquationSeparate(GlConst.GL_FUNC_ADD, GlConst.GL_FUNC_ADD);
        GpuSampler nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        for (int i = 0; i < transmittanceTargetViews.length; i++) {
            TextureBinder.setupTexture(Samplers.VANILLA_BINS[i], transmittanceTargetViews[i], nearestSampler);
        }
        TextureBinder.setupTexture(Samplers.DEPTH_RANGE, depthBoundsCulledTargetView, nearestSampler);
    }

    /**
     * Composite the accumulated luminance onto the main framebuffer.
     */
    public void composite() {
        RenderTarget mainTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GlDevice device = GlContext.device();
        int fbo = device.frameBufferCache().getFbo(
            device.directStateAccess(),
            List.of((FrameBufferAttachment) mainTarget.getColorTextureView()),
            (FrameBufferAttachment) mainTarget.getDepthTextureView()
        );
        GlContext.state()._glBindFramebuffer(GlConst.GL_FRAMEBUFFER, fbo);

        // The composite shader writes out the closest depth to gl_FragDepth.
        // depthMask = true: OIT stuff renders on top of other transparent stuff.
        // depthMask = false: other transparent stuff renders on top of OIT stuff.
        // If Neo gets wavelet OIT we can use their hooks to be correct with everything.
        GlContext.state()._depthMask(true);
        GlContext.state()._colorMask(ColorTargetState.WRITE_ALL);
        GlContext.state()._enableBlend(0);

        // We rely on the blend func to achieve:
        // final color = (1 - transmittance_total) * sum(color_f * alpha_f * transmittance_f) / sum(alpha_f * transmittance_f)
        //			+ color_dst * transmittance_total
        //
        // Though note that the alpha value we emit in the fragment shader is actually (1. - transmittance_total).
        // The extra inversion step is so we can have a sane alpha value written out for the fabulous blit shader to consume.
        GlContext.state()._blendFuncSeparate(
            GlConst.GL_SRC_ALPHA,
            GlConst.GL_ONE_MINUS_SRC_ALPHA,
            GlConst.GL_ONE,
            GlConst.GL_ONE_MINUS_SRC_ALPHA
        );
        GlContext.state()._blendEquationSeparate(GlConst.GL_FUNC_ADD, GlConst.GL_FUNC_ADD);
        GlContext.state()._depthFunc(GL32.GL_ALWAYS);

        GlTextureUnit.T0.makeActive();
        GlContext.state()._bindTexture(accumulate);

        // Clears sampler before texture is accessed.
        // Not doing that is a problem if the sampler expects mipmap data
        // but there is none written to the texture, because it can lead to the operation failing.
        // This is exactly what broke the rendering of semi-transparent blocks on macOS,
        // because it does fail there and creates a zero texture,
        // which in turn leads to all semi-transparent blocks being rendered, regardless of how far away they are.
        GL33C.glBindSampler(GlTextureUnit.T0.number, 0);

        programs.getOitCompositeProgram().bind();

        drawFullscreenQuad();

        GL33C.glBindSampler(Samplers.NOISE.number, 0);
    }

    public void delete() {
        deleteTextures();
        GL32.glDeleteVertexArrays(vao);
    }

    private void drawFullscreenQuad() {
        // Empty VAO, the actual full screen triangle is generated in the vertex shader
        GlContext.bindVertexArray(vao);

        GL32.glDrawArrays(GL32.GL_TRIANGLES, 0, 3);
    }

    private void deleteTextures() {
        if (depthBounds != -1) {
            GL32.glDeleteTextures(depthBounds);
        }
        if (coefficients != -1) {
            GL32.glDeleteTextures(coefficients);
        }
        if (accumulate != -1) {
            GL32.glDeleteTextures(accumulate);
        }
        if (fbo != -1) {
            GL32.glDeleteFramebuffers(fbo);
        }

        // We sometimes get the same texture ID back when creating new textures,
        // so bind zero to clear the GlStateManager
        Samplers.COEFFICIENTS.makeActive();
        GlContext.state()._bindTexture(0);
        Samplers.DEPTH_RANGE.makeActive();
        GlContext.state()._bindTexture(0);
    }

    private void maybeResizeFBO(int width, int height) {
        if (lastWidth == width && lastHeight == height) {
            return;
        }

        lastWidth = width;
        lastHeight = height;

        deleteTextures();

        if (GlCompat.SUPPORTS_DSA) {
            fbo = GL46.glCreateFramebuffers();

            depthBounds = GL46.glCreateTextures(GL46.GL_TEXTURE_2D);
            coefficients = GL46.glCreateTextures(GL46.GL_TEXTURE_2D_ARRAY);
            accumulate = GL46.glCreateTextures(GL46.GL_TEXTURE_2D);

            GL46.glTextureStorage2D(depthBounds, 1, GL32.GL_RG32F, width, height);
            GL46.glTextureStorage3D(coefficients, 1, GL32.GL_RGBA16F, width, height, 4);
            GL46.glTextureStorage2D(accumulate, 1, GL32.GL_RGBA16F, width, height);

            GL46.glNamedFramebufferTexture(fbo, GL32.GL_COLOR_ATTACHMENT0, depthBounds, 0);
            GL46.glNamedFramebufferTextureLayer(fbo, GL32.GL_COLOR_ATTACHMENT1, coefficients, 0, 0);
            GL46.glNamedFramebufferTextureLayer(fbo, GL32.GL_COLOR_ATTACHMENT2, coefficients, 0, 1);
            GL46.glNamedFramebufferTextureLayer(fbo, GL32.GL_COLOR_ATTACHMENT3, coefficients, 0, 2);
            GL46.glNamedFramebufferTextureLayer(fbo, GL32.GL_COLOR_ATTACHMENT4, coefficients, 0, 3);
            GL46.glNamedFramebufferTexture(fbo, GL32.GL_COLOR_ATTACHMENT5, accumulate, 0);
        } else {
            fbo = GL46.glGenFramebuffers();

            depthBounds = GL32.glGenTextures();
            coefficients = GL32.glGenTextures();
            accumulate = GL32.glGenTextures();

            GlTextureUnit.T0.makeActive();
            GlContext.state()._bindTexture(0);

            GL32.glBindTexture(GL32.GL_TEXTURE_2D, depthBounds);
            GL32.glTexImage2D(GL32.GL_TEXTURE_2D, 0, GL32.GL_RG32F, width, height, 0, GL32.GL_RG, GL32.GL_FLOAT, 0);

            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_MIN_FILTER, GL32.GL_NEAREST);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_MAG_FILTER, GL32.GL_NEAREST);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_WRAP_S, GL32.GL_CLAMP_TO_EDGE);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_WRAP_T, GL32.GL_CLAMP_TO_EDGE);

            GL32.glBindTexture(GL32.GL_TEXTURE_2D_ARRAY, coefficients);
            GL32.glTexImage3D(
                GL32.GL_TEXTURE_2D_ARRAY,
                0,
                GL32.GL_RGBA16F,
                width,
                height,
                4,
                0,
                GL32.GL_RGBA,
                GL32.GL_FLOAT,
                0
            );

            GL32.glTexParameteri(GL32.GL_TEXTURE_2D_ARRAY, GL32.GL_TEXTURE_MIN_FILTER, GL32.GL_NEAREST);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D_ARRAY, GL32.GL_TEXTURE_MAG_FILTER, GL32.GL_NEAREST);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D_ARRAY, GL32.GL_TEXTURE_WRAP_S, GL32.GL_CLAMP_TO_EDGE);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D_ARRAY, GL32.GL_TEXTURE_WRAP_T, GL32.GL_CLAMP_TO_EDGE);

            GL32.glBindTexture(GL32.GL_TEXTURE_2D, accumulate);
            GL32.glTexImage2D(GL32.GL_TEXTURE_2D, 0, GL32.GL_RGBA16F, width, height, 0, GL32.GL_RGBA, GL32.GL_FLOAT, 0);

            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_MIN_FILTER, GL32.GL_NEAREST);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_MAG_FILTER, GL32.GL_NEAREST);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_WRAP_S, GL32.GL_CLAMP_TO_EDGE);
            GL32.glTexParameteri(GL32.GL_TEXTURE_2D, GL32.GL_TEXTURE_WRAP_T, GL32.GL_CLAMP_TO_EDGE);

            // Unbinds both the GL_TEXTURE_2D and the GL_TEXTURE_2D_ARRAY because otherwise GlStateManager doesn't know they are bound and wouldn't unset them if asked to
            GL32.glBindTexture(GL32.GL_TEXTURE_2D, 0);
            GL32.glBindTexture(GL32.GL_TEXTURE_2D_ARRAY, 0);

            GlContext.state()._glBindFramebuffer(GL32.GL_FRAMEBUFFER, fbo);

            GL46.glFramebufferTexture(GL32.GL_FRAMEBUFFER, GL32.GL_COLOR_ATTACHMENT0, depthBounds, 0);
            GL46.glFramebufferTextureLayer(GL32.GL_FRAMEBUFFER, GL32.GL_COLOR_ATTACHMENT1, coefficients, 0, 0);
            GL46.glFramebufferTextureLayer(GL32.GL_FRAMEBUFFER, GL32.GL_COLOR_ATTACHMENT2, coefficients, 0, 1);
            GL46.glFramebufferTextureLayer(GL32.GL_FRAMEBUFFER, GL32.GL_COLOR_ATTACHMENT3, coefficients, 0, 2);
            GL46.glFramebufferTextureLayer(GL32.GL_FRAMEBUFFER, GL32.GL_COLOR_ATTACHMENT4, coefficients, 0, 3);
            GL46.glFramebufferTexture(GL32.GL_FRAMEBUFFER, GL32.GL_COLOR_ATTACHMENT5, accumulate, 0);
        }
    }
}
