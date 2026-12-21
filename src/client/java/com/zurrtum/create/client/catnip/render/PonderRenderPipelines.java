package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

import static com.zurrtum.create.client.ponder.Ponder.MOD_ID;

public class PonderRenderPipelines {
    public static final DepthStencilState DEFAULT_TEST_NOT_WRITE = new DepthStencilState(
        CompareOp.GREATER_THAN_OR_EQUAL,
        false
    );
    public static final Snippet MATRICES_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .buildSnippet();
    public static final Snippet MATRICES_FOG_SNIPPET = RenderPipeline.builder(MATRICES_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.FOG).buildSnippet();
    private static final Identifier ENTITY_BLOCK_ID = Identifier.fromNamespaceAndPath(MOD_ID, "entity_block");
    public static final Snippet ENTITY_BLOCK_NO_FORMAT_SNIPPET = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
        .withVertexShader(ENTITY_BLOCK_ID).withFragmentShader(ENTITY_BLOCK_ID)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState.DEFAULT).buildSnippet();
    public static final Snippet OIT_ENTITY_BLOCK_NO_FORMAT_SNIPPET = RenderPipeline.builder()
        .withVertexShader(ENTITY_BLOCK_ID).withFragmentShader(ENTITY_BLOCK_ID)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withShaderDefine("ALPHA_CUTOUT", 0.1F).buildSnippet();
    public static final Snippet ENTITY_BLOCK_SNIPPET = RenderPipeline.builder(ENTITY_BLOCK_NO_FORMAT_SNIPPET)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY).buildSnippet();
    public static final Snippet ENTITY_BLOCK_LIGHT_SNIPPET = RenderPipeline.builder(ENTITY_BLOCK_NO_FORMAT_SNIPPET)
        .withVertexBinding(0, DefaultVertexFormat.BLOCK).buildSnippet();
    public static final Snippet OIT_ENTITY_BLOCK_SNIPPET = RenderPipeline.builder(OIT_ENTITY_BLOCK_NO_FORMAT_SNIPPET)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY).buildSnippet();
    public static final Snippet OIT_ENTITY_BLOCK_LIGHT_SNIPPET = RenderPipeline.builder(
        OIT_ENTITY_BLOCK_NO_FORMAT_SNIPPET).withVertexBinding(0, DefaultVertexFormat.BLOCK).buildSnippet();
    public static final RenderPipeline ENTITY_BLOCK_SOLID = solid(
        "entity_block_solid",
        ENTITY_BLOCK_SNIPPET,
        "OVERWORLD"
    );
    public static final RenderPipeline ENTITY_BLOCK_CUTOUT = cutout(
        "entity_block_cutout",
        ENTITY_BLOCK_SNIPPET,
        "OVERWORLD"
    );
    public static final RenderPipeline ENTITY_BLOCK_TRANSLUCENT = translucent(
        "entity_block_translucent",
        ENTITY_BLOCK_SNIPPET,
        "OVERWORLD"
    );
    public static final OitPipelineSet OIT_ENTITY_BLOCK_TRANSLUCENT = oit(
        "entity_block_translucent",
        OIT_ENTITY_BLOCK_SNIPPET,
        "OVERWORLD"
    );
    public static final RenderPipeline ENTITY_BLOCK_LIGHT_SOLID = solid(
        "entity_block_light_solid",
        ENTITY_BLOCK_LIGHT_SNIPPET
    );
    public static final RenderPipeline ENTITY_BLOCK_LIGHT_CUTOUT = cutout(
        "entity_block_light_cutout",
        ENTITY_BLOCK_LIGHT_SNIPPET
    );
    public static final RenderPipeline ENTITY_BLOCK_LIGHT_TRANSLUCENT = translucent(
        "entity_block_light_translucent",
        ENTITY_BLOCK_LIGHT_SNIPPET
    );
    public static final OitPipelineSet OIT_ENTITY_BLOCK_LIGHT_TRANSLUCENT = oit(
        "entity_block_light_translucent",
        OIT_ENTITY_BLOCK_LIGHT_SNIPPET
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_SOLID = solid(
        "nether_entity_block_solid",
        ENTITY_BLOCK_SNIPPET,
        "NETHER"
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_CUTOUT = cutout(
        "nether_entity_block_cutout",
        ENTITY_BLOCK_SNIPPET,
        "NETHER"
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_TRANSLUCENT = translucent(
        "nether_entity_block_translucent",
        ENTITY_BLOCK_SNIPPET,
        "NETHER"
    );
    public static final OitPipelineSet OIT_NETHER_ENTITY_BLOCK_TRANSLUCENT = oit(
        "nether_entity_block_translucent",
        OIT_ENTITY_BLOCK_SNIPPET,
        "NETHER"
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_LIGHT_SOLID = solid(
        "nether_entity_block_light_solid",
        ENTITY_BLOCK_LIGHT_SNIPPET,
        "NETHER_LIGHT"
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_LIGHT_CUTOUT = cutout(
        "nether_entity_block_light_cutout",
        ENTITY_BLOCK_LIGHT_SNIPPET,
        "NETHER_LIGHT"
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_LIGHT_TRANSLUCENT = translucent(
        "nether_entity_block_light_translucent",
        ENTITY_BLOCK_LIGHT_SNIPPET,
        "NETHER_LIGHT"
    );
    public static final OitPipelineSet OIT_NETHER_ENTITY_BLOCK_LIGHT_TRANSLUCENT = oit(
        "nether_entity_block_light_translucent",
        OIT_ENTITY_BLOCK_LIGHT_SNIPPET,
        "NETHER_LIGHT"
    );
    public static final RenderPipeline GUI = RenderPipeline.builder(MATRICES_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/gui")).withVertexShader("core/gui")
        .withFragmentShader("core/gui").withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DEFAULT_TEST_NOT_WRITE).build();
    private static final Snippet ENTITY_TRANSLUCENT_SNIPPET = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
        .withVertexShader("core/entity").withFragmentShader("core/entity")
        .withBindGroupLayout(BindGroupLayouts.LIGHTING)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withShaderDefine("ALPHA_CUTOUT", 0.1F).withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(DEFAULT_TEST_NOT_WRITE).buildSnippet();
    public static final RenderPipeline ENTITY_TRANSLUCENT_CULL = RenderPipeline.builder(ENTITY_TRANSLUCENT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_translucent_cull")).build();
    public static final RenderPipeline ENTITY_TRANSLUCENT = RenderPipeline.builder(ENTITY_TRANSLUCENT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_translucent"))
        .withShaderDefine("PER_FACE_LIGHTING").withCull(false).build();

    // The GUI pass has no depth attachment, so these have no depth state.
    public static final GuiPipeline GUI_QUADS = gui("position_color_quads", PrimitiveTopology.QUADS);
    public static final GuiPipeline GUI_TRIANGLE_FAN = gui("triangle_fan", PrimitiveTopology.TRIANGLE_FAN);
    public static final GuiPipeline GUI_TRIANGLES = gui("position_color_triangles", PrimitiveTopology.TRIANGLES);
    public static final GuiPipeline GUI_TRIANGLE_STRIP = gui(
        "position_color_strip",
        PrimitiveTopology.TRIANGLE_STRIP
    );

    private static RenderPipeline.Builder entityBlock(String name, Snippet snippet, String... defines) {
        RenderPipeline.Builder builder = RenderPipeline.builder(snippet)
            .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/" + name));
        for (String define : defines) {
            builder.withShaderDefine(define);
        }
        return builder;
    }

    private static RenderPipeline solid(String name, Snippet snippet, String... defines) {
        return entityBlock(name, snippet, defines).withColorTargetState(ColorTargetState.DEFAULT).build();
    }

    private static RenderPipeline cutout(String name, Snippet snippet, String... defines) {
        return entityBlock(name, snippet, defines).withShaderDefine("ALPHA_CUTOUT", 0.5F)
            .withColorTargetState(ColorTargetState.DEFAULT).build();
    }

    private static RenderPipeline translucent(String name, Snippet snippet, String... defines) {
        return entityBlock(name, snippet, defines).withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build();
    }

    private static OitPipelineSet oit(String name, Snippet snippet, String... defines) {
        RenderPipeline.Builder base = RenderPipeline.builder(snippet);
        for (String define : defines) {
            base.withShaderDefine(define);
        }
        return OitPipelineSet.create(
            MOD_ID,
            name,
            base.buildSnippet(),
            accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
        );
    }

    private static GuiPipeline gui(String name, PrimitiveTopology topology) {
        RenderPipeline pipeline = RenderPipeline.builder(MATRICES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/" + name))
            .withVertexShader("core/position_color").withFragmentShader("core/position_color")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(topology).withCull(false)
            .build();
        return GuiPipeline.of(() -> pipeline);
    }
}
