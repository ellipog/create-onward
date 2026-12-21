package com.zurrtum.create.client.flywheel.backend.gl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlRenderPass;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import org.lwjgl.opengl.GL33C;

/**
 * Access to vanilla's OpenGL backend, and the binds it doesn't track.
 *
 * <p>Vanilla binds buffers, vertex arrays and programs straight through LWJGL, so what is bound when
 * Flywheel starts drawing is unknown. Flywheel binds everything it needs, and {@link #release} makes
 * vanilla do the same afterwards.
 */
public final class GlContext {
    private GlContext() {
    }

    public static GlDevice device() {
        return (GlDevice) ((FrontendGpuDevice) RenderSystem.getDevice()).backend;
    }

    public static GlStateManager state() {
        return device().stateManager();
    }

    public static int textureId(GpuTexture texture) {
        return ((FrameBufferAttachment) texture).glId();
    }

    public static void bindVertexArray(int vao) {
        GL33C.glBindVertexArray(vao);
    }

    public static void bindBuffer(int target, int buffer) {
        GL33C.glBindBuffer(target, buffer);
    }

    public static void useProgram(int program) {
        GL33C.glUseProgram(program);
    }

    /**
     * Hands the context back to vanilla in the middle of a render pass.
     */
    public static void release(RenderPass renderPass) {
        // Vanilla may bind an index buffer outside a draw, which would change the bound vertex array.
        bindVertexArray(0);

        if (!(renderPass instanceof FrontendRenderPass frontend) || !(frontend.backend instanceof GlRenderPass pass)) {
            return;
        }

        pass.encoder.lastPipeline = null;
        pass.vertexBufferDirty = true;
        pass.indexBufferDirty = pass.indexBuffer != null;
        pass.pushConstantsDirty = pass.pushConstants != null;
        pass.scissorStateDirty = true;
        for (int i = 0; i < pass.dirtyUniforms.size(); i++) {
            pass.dirtyUniforms.set(i, true);
        }
        pass.anyUniformDirty = true;
    }
}
