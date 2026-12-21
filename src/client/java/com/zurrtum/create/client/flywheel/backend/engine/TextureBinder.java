package com.zurrtum.create.client.flywheel.backend.engine;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.GlSampler;
import com.zurrtum.create.client.flywheel.backend.Samplers;
import com.zurrtum.create.client.flywheel.backend.gl.GlContext;
import com.zurrtum.create.client.flywheel.backend.gl.GlTextureUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL33C;

public class TextureBinder {
    public static void bindLightAndOverlay() {
        GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        setupTexture(Samplers.OVERLAY, gameRenderer.overlayTexture().getTextureView(), sampler);
        setupTexture(Samplers.LIGHT, gameRenderer.lightmap(), sampler);
    }

    public static void setupTexture(GlTextureUnit unit, GpuTextureView textureView, GpuSampler sampler) {
        unit.makeActive();
        GpuTexture texture = textureView.texture();
        int target;
        if ((texture.usage() & GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0) {
            target = GL13.GL_TEXTURE_CUBE_MAP;
            GL11.glBindTexture(target, GlContext.textureId(texture));
        } else {
            target = GlConst.GL_TEXTURE_2D;
            GlContext.state()._bindTexture(GlContext.textureId(texture));
        }
        GL33C.glBindSampler(unit.number, ((GlSampler) sampler).getId());
        int mipLevel = textureView.baseMipLevel();
        GL11.glTexParameteri(target, GL12.GL_TEXTURE_BASE_LEVEL, mipLevel);
        GL11.glTexParameteri(target, GL12.GL_TEXTURE_MAX_LEVEL, mipLevel + textureView.mipLevels() - 1);
    }
}
