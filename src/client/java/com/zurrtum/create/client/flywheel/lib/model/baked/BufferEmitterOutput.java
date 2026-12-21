package com.zurrtum.create.client.flywheel.lib.model.baked;

import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.block.BlockQuadOutput;

import java.util.function.Function;

/**
 * Implemented via Mixin
 * The output needs to implement FabricEmitterSupplier.
 */
public interface BufferEmitterOutput extends BlockQuadOutput {
    Pose IDENTITY = new Pose();

    <T extends BufferEmitterOutput, Emitter> Emitter getOrCreateEmitter(Function<T, Emitter> func);
}
