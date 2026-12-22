package com.zurrtum.create.client.catnip.gui.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public record GpuTexture(int width, int height, com.mojang.renderpearl.api.textures.GpuTexture texture,
                         GpuTextureView textureView, com.mojang.renderpearl.api.textures.GpuTexture depthTexture,
                         GpuTextureView depthTextureView) {
    private static final Set<GpuTexture> OPEN = Collections.newSetFromMap(new IdentityHashMap<>());

    public static GpuTexture create(int size) {
        return create(size, size, 1);
    }

    public static GpuTexture create(int width, int height) {
        return create(width, height, 1);
    }

    public static GpuTexture create(int width, int height, int factor) {
        GpuDevice gpuDevice = RenderSystem.getDevice();
        com.mojang.renderpearl.api.textures.GpuTexture texture = gpuDevice.createTexture(
            () -> "UI Item Transform texture",
            13,
            GpuFormat.RGBA8_UNORM,
            width * factor,
            height * factor,
            1,
            1
        );
        GpuTextureView textureView = gpuDevice.createTextureView(texture);
        com.mojang.renderpearl.api.textures.GpuTexture depthTexture = gpuDevice.createTexture(
            () -> "UI Item Transform depth texture",
            9,
            GpuFormat.D32_FLOAT,
            texture.getWidth(0),
            texture.getHeight(0),
            1,
            1
        );
        GpuTextureView depthTextureView = gpuDevice.createTextureView(depthTexture);
        GpuTexture created = new GpuTexture(width, height, texture, textureView, depthTexture, depthTextureView);
        OPEN.add(created);
        return created;
    }

    /**
     * Closes the textures still open when the game exits.
     */
    public static void closeAll() {
        List.copyOf(OPEN).forEach(GpuTexture::close);
    }

    public void prepare(Projection projection, ProjectionMatrixBuffer projectionMatrixBuffer) {
        RenderSystem.getDevice().createCommandEncoder()
            .clearColorAndDepthTextures(texture, GuiRenderer.CLEAR_COLOR, depthTexture, 0);
        projection.setupOrtho(-1000.0F, 1000.0F, width, height, true);
        RenderSystem.setProjectionMatrix(projectionMatrixBuffer.getBuffer(projection), ProjectionType.ORTHOGRAPHIC);
    }

    public void render(FeatureRenderDispatcher featureRenderDispatcher, SubmitNodeStorage submitNodeStorage) {
        render(featureRenderDispatcher, submitNodeStorage, textureView, depthTextureView);
    }

    public static void render(
        FeatureRenderDispatcher featureRenderDispatcher,
        SubmitNodeStorage submitNodeStorage,
        GpuTextureView textureView,
        GpuTextureView depthTextureView
    ) {
        try (FeatureRenderDispatcher.PreparedFrame frame = featureRenderDispatcher.prepareFrame(submitNodeStorage);
             RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                 () -> "UI Item Transform texture",
                 RenderPassLayouts.COLOR_DEPTH,
                 textureView,
                 depthTextureView
             )) {
            RenderSystem.bindDefaultUniforms(renderPass);
            FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
        }
    }

    public void close() {
        OPEN.remove(this);
        texture.close();
        textureView.close();
        depthTexture.close();
        depthTextureView.close();
    }
}
