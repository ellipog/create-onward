package com.zurrtum.create.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.zurrtum.create.client.catnip.render.PonderRenderPipelines;
import com.zurrtum.create.client.foundation.render.AllRenderPipelines;
import it.unimi.dsi.fastutil.Function;
import net.irisshaders.iris.pipeline.IrisPipelines;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.RenderPipelines.BlockParameters;
import net.minecraft.client.renderer.pipeline.RenderPipelines.EntityParameters;
import net.minecraft.client.renderer.pipeline.RenderPipelines.ParticleParameters;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IrisPipelines.class)
public abstract class IrisPipelinesMixin {
    @Shadow(remap = false)
    private static void assignToShadow(RenderPipeline pipeline, Function<IrisRenderingPipeline, ShaderKey> o) {
    }

    @Unique
    private static RenderPipeline entity(EntityRenderPipelineVariant variant) {
        return RenderPipelines.entity(new EntityParameters(variant, null));
    }

    @Unique
    private static RenderPipeline block(BlockRenderPipelineVariant variant) {
        return RenderPipelines.block(new BlockParameters(variant, null));
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void add(CallbackInfo ci) {
        RenderPipeline entityCutout = entity(EntityRenderPipelineVariant.CUTOUT_CULL);
        RenderPipeline entityTranslucentCull = entity(EntityRenderPipelineVariant.TRANSLUCENT_CULL);
        RenderPipeline blockSolid = block(BlockRenderPipelineVariant.SOLID);
        RenderPipeline blockCutout = block(BlockRenderPipelineVariant.CUTOUT);
        RenderPipeline blockTranslucent = block(BlockRenderPipelineVariant.TRANSLUCENT);
        IrisPipelines.copyPipeline(entityCutout, PonderRenderPipelines.ENTITY_BLOCK_SOLID);
        IrisPipelines.copyPipeline(entityCutout, PonderRenderPipelines.ENTITY_BLOCK_CUTOUT);
        IrisPipelines.copyPipeline(
            entityTranslucentCull,
            PonderRenderPipelines.ENTITY_BLOCK_TRANSLUCENT
        );
        IrisPipelines.copyPipeline(blockSolid, PonderRenderPipelines.ENTITY_BLOCK_LIGHT_SOLID);
        IrisPipelines.copyPipeline(blockCutout, PonderRenderPipelines.ENTITY_BLOCK_LIGHT_CUTOUT);
        IrisPipelines.copyPipeline(
            blockTranslucent,
            PonderRenderPipelines.ENTITY_BLOCK_LIGHT_TRANSLUCENT
        );
        IrisPipelines.copyPipeline(entityCutout, PonderRenderPipelines.NETHER_ENTITY_BLOCK_SOLID);
        IrisPipelines.copyPipeline(
            entityCutout,
            PonderRenderPipelines.NETHER_ENTITY_BLOCK_CUTOUT
        );
        IrisPipelines.copyPipeline(
            entityTranslucentCull,
            PonderRenderPipelines.NETHER_ENTITY_BLOCK_TRANSLUCENT
        );
        IrisPipelines.copyPipeline(blockSolid, PonderRenderPipelines.NETHER_ENTITY_BLOCK_LIGHT_SOLID);
        IrisPipelines.copyPipeline(
            blockCutout,
            PonderRenderPipelines.NETHER_ENTITY_BLOCK_LIGHT_CUTOUT
        );
        IrisPipelines.copyPipeline(
            blockTranslucent,
            PonderRenderPipelines.NETHER_ENTITY_BLOCK_LIGHT_TRANSLUCENT
        );
        IrisPipelines.copyPipeline(
            entityTranslucentCull,
            PonderRenderPipelines.ENTITY_TRANSLUCENT_CULL
        );
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.TRANSLUCENT), PonderRenderPipelines.ENTITY_TRANSLUCENT);
        IrisPipelines.copyPipeline(
            RenderPipelines.particle(new ParticleParameters(ParticleRenderPipelineVariant.TRANSLUCENT, null)),
            AllRenderPipelines.CUBE
        );
        IrisPipelines.assignPipeline(AllRenderPipelines.GLOWING, ShaderKey.BLOCK_ENTITY_BRIGHT);
        IrisPipelines.assignPipeline(AllRenderPipelines.GLOWING_TRANSLUCENT, ShaderKey.BE_TRANSLUCENT);
        IrisPipelines.assignPipeline(AllRenderPipelines.ADDITIVE, ShaderKey.BE_TRANSLUCENT);
        assignToShadow(AllRenderPipelines.ADDITIVE, p -> ShaderKey.SHADOW_TRANSLUCENT);
        assignToShadow(AllRenderPipelines.GLOWING, p -> ShaderKey.SHADOW_LIGHTNING);
        assignToShadow(AllRenderPipelines.GLOWING_TRANSLUCENT, p -> ShaderKey.SHADOW_LIGHTNING);
    }
}
