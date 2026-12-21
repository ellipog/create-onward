package com.zurrtum.create.client.flywheel.lib.model.baked;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.model.NormalsBakedQuad;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import org.joml.Vector3fc;

/**
 * Writes quads into entity format buffers at an offset. The game only has this for chunk sections, which use a
 * packed format of their own.
 */
public final class QuadWriter {
    private QuadWriter() {
    }

    public static void putBlockQuad(
        VertexConsumer buffer,
        float x,
        float y,
        float z,
        BakedQuad quad,
        QuadInstance instance
    ) {
        Vector3fc normal = ((NormalsBakedQuad) (Object) quad).create$getNormal(quad.direction().getUnitVec3f());
        int lightEmission = quad.materialInfo().lightEmission();
        int color = instance.getColor();
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc position = quad.position(vertex);
            long uv = quad.packedUV(vertex);
            buffer.addVertex(
                position.x() + x,
                position.y() + y,
                position.z() + z,
                ARGB.scaleRGB(color, instance.getBrightness(vertex)),
                UVPair.unpackU(uv),
                UVPair.unpackV(uv),
                instance.overlayCoords(),
                instance.getLightCoordsWithEmission(vertex, lightEmission),
                normal.x(),
                normal.y(),
                normal.z()
            );
        }
    }

    public static void putFluidQuad(
        VertexConsumer buffer,
        float x,
        float y,
        float z,
        BakedQuad quad,
        int tintColor,
        int brightness,
        int lightCoords
    ) {
        int color = ARGB.scaleRGB(tintColor, brightness);
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc position = quad.position(vertex);
            long uv = quad.packedUV(vertex);
            buffer.addVertex(
                position.x() + x,
                position.y() + y,
                position.z() + z,
                color,
                UVPair.unpackU(uv),
                UVPair.unpackV(uv),
                OverlayTexture.NO_OVERLAY,
                lightCoords,
                0,
                1,
                0
            );
        }
    }
}
