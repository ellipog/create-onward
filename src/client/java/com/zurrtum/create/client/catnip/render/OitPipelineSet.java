package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The three pipelines a translucent render type draws with, one for each order-independent transparency stage.
 */
public record OitPipelineSet(RenderPipeline depthBounds, RenderPipeline transmittance, RenderPipeline accumulate) {
    /**
     * @param base            the state shared by all stages, without a location or color targets
     * @param accumulateSetup what only the stage that outputs color needs, such as the lightmap
     */
    public static OitPipelineSet create(
        String namespace,
        String name,
        RenderPipeline.Snippet base,
        Consumer<RenderPipeline.Builder> accumulateSetup
    ) {
        RenderPipeline.Builder accumulate = stage(namespace, name, base, OitStage.ACCUMULATE);
        accumulateSetup.accept(accumulate);
        return new OitPipelineSet(
            stage(namespace, name, base, OitStage.DEPTH_BOUNDS).build(),
            stage(namespace, name, base, OitStage.TRANSMITTANCE).build(),
            accumulate.build()
        );
    }

    private static RenderPipeline.Builder stage(
        String namespace,
        String name,
        RenderPipeline.Snippet base,
        OitStage stage
    ) {
        String prefix;
        RenderPipeline.Snippet snippet;
        switch (stage) {
            case DEPTH_BOUNDS -> {
                prefix = "pipeline/oit_depth_bounds_";
                snippet = RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET;
            }
            case TRANSMITTANCE -> {
                prefix = "pipeline/oit_transmittance_";
                snippet = RenderPipelines.OIT_TRANSMITTANCE_SNIPPET;
            }
            case ACCUMULATE -> {
                prefix = "pipeline/oit_accumulate_";
                snippet = RenderPipelines.OIT_ACCUMULATE_SNIPPET;
            }
            default -> throw new IllegalArgumentException("Unsupported OIT stage " + stage);
        }
        return RenderPipeline.builder(base, snippet)
            .withLocation(Identifier.fromNamespaceAndPath(namespace, prefix + name));
    }

    public RenderPipeline get(OitStage stage) {
        return switch (stage) {
            case DEPTH_BOUNDS -> depthBounds;
            case TRANSMITTANCE -> transmittance;
            case ACCUMULATE -> accumulate;
        };
    }

    /**
     * @param nonOit the pipeline used when order-independent transparency is off
     */
    public Function<@Nullable OitStage, @Nullable RenderPipeline> or(RenderPipeline nonOit) {
        return stage -> stage == null ? nonOit : get(stage);
    }
}
