package com.zurrtum.create.client.gametest;

import com.zurrtum.create.client.flywheel.impl.FabricFlwConfig;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Shows every item and block, and looks for models that didn't load.
 */
public class TestModels extends ClientTest {
	/** Upstream leaves these see-through as well. */
	private static final Set<String> KNOWN_HOLES = Set.of(
		"copycat_base", "copycat_bars", "elevator_contact", "elevator_pulley", "encased_fan", "mechanical_drill",
		"mechanical_saw", "metal_bracket", "millstone", "redstone_contact", "wooden_bracket"
	);
	private static final int COLUMNS = 20;
	private static final int ROWS = 10;
	private static final int BLOCK_COLUMNS = 16;
	private static final int BLOCK_ROWS = 6;

	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(this::findMissingModels);
		context.runOnClient(this::findHoles);

		List<ItemStack> items = BuiltInRegistries.ITEM.entrySet().stream()
			.filter(entry -> entry.getKey().identifier().getNamespace().equals("create"))
			.map(entry -> new ItemStack(entry.getValue()))
			.toList();
		for (int start = 0; start < items.size(); start += COLUMNS * ROWS) {
			List<ItemStack> page = items.subList(start, Math.min(start + COLUMNS * ROWS, items.size()));
			context.setScreen(() -> new ItemPage(page));
			context.waitTicks(3);
			context.takeScreenshot("items-" + start / (COLUMNS * ROWS));
		}
		context.setScreen(() -> null);

		List<Block> blocks = BuiltInRegistries.BLOCK.entrySet().stream()
			.filter(entry -> entry.getKey().identifier().getNamespace().equals("create"))
			.map(java.util.Map.Entry::getValue)
			.toList();
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runOnServer(server -> {
			for (int i = 0; i < blocks.size(); i++) {
				server.overworld().setBlock(
					floor(i % BLOCK_COLUMNS * 2, i / BLOCK_COLUMNS * 2),
					blocks.get(i).defaultBlockState(),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
				);
			}
		});
		context.runOnClient(client -> client.gui.hud.toggle());
		for (String backend : List.of("flywheel:off", "flywheel:indirect")) {
			context.runOnClient(client -> {
				FabricFlwConfig.INSTANCE.client.backend.set(backend);
				client.levelExtractor.allChanged();
			});
			for (int row = 0; row * BLOCK_COLUMNS < blocks.size(); row += BLOCK_ROWS) {
				moveTo(world, BLOCK_COLUMNS - 0.5, FLOOR + 11, row * 2 - 6.5, 0, 45);
				world.getConnection().waitForChunksRender();
				context.waitTicks(5);
				context.takeScreenshot("blocks-" + backend.replace("flywheel:", "") + "-" + row / BLOCK_ROWS);
			}
		}
		context.runOnClient(client -> client.gui.hud.toggle());
	}

	private void findMissingModels(Minecraft client) {
		Predicate<String> ours = "create"::equals;
		BuiltInRegistries.ITEM.entrySet().stream().filter(entry -> ours.test(entry.getKey().identifier().getNamespace())).forEach(entry -> {
			var model = new ItemStack(entry.getValue()).get(DataComponents.ITEM_MODEL);
			if (entry.getValue() != Items.AIR && (model == null || client.getModelManager().getItemModel(model) instanceof MissingItemModel)) {
				problem("no model for item " + entry.getKey().identifier());
			}
		});
		BlockStateModelSet models = client.getModelManager().getBlockStateModelSet();
		BuiltInRegistries.BLOCK.entrySet().stream().filter(entry -> ours.test(entry.getKey().identifier().getNamespace())).forEach(entry -> {
			for (BlockState state : entry.getValue().getStateDefinition().getPossibleStates()) {
				if (state.getRenderShape() != RenderShape.INVISIBLE && models.get(state) == models.missingModel()) {
					problem("no model for block " + state);
					break;
				}
			}
		});
	}

	/** A block that hides its neighbor's face has to cover that face, otherwise you can see through the world there. */
	private void findHoles(Minecraft client) {
		BlockStateModelSet models = client.getModelManager().getBlockStateModelSet();
		BuiltInRegistries.BLOCK.entrySet().stream().filter(entry -> entry.getKey().identifier().getNamespace().equals("create")).forEach(entry -> {
			Set<String> holes = new TreeSet<>();
			for (BlockState state : entry.getValue().getStateDefinition().getPossibleStates()) {
				List<BlockStateModelPart> parts = new ArrayList<>();
				models.get(state).collectParts(RandomSource.create(0), parts);
				for (Direction side : Direction.values()) {
					if (Block.isShapeFullBlock(state.getFaceOcclusionShape(side)) && covered(parts, side) < 0.99) {
						holes.add(side.getName());
					}
				}
			}
			if (!holes.isEmpty() && !KNOWN_HOLES.contains(entry.getKey().identifier().getPath())) {
				problem("see through the neighbor of " + entry.getKey().identifier() + " at " + holes);
			}
		});
	}

	private static double covered(List<BlockStateModelPart> parts, Direction side) {
		double area = 0;
		float plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
		for (BlockStateModelPart part : parts) {
			for (BakedQuad quad : Stream.concat(part.getQuads(side).stream(), part.getQuads(null).stream()).toList()) {
				boolean onSide = quad.direction() == side && quad.materialInfo().layer() == ChunkSectionLayer.SOLID;
				for (int i = 0; i < 4; i++) {
					Vector3fc corner = quad.position(i);
					onSide &= Math.abs(side.getAxis().choose(corner.x(), corner.y(), corner.z()) - plane) < 0.001;
				}
				if (onSide) {
					Vector3f edge = quad.position(1).sub(quad.position(0), new Vector3f());
					area += edge.cross(quad.position(3).sub(quad.position(0), new Vector3f())).length();
				}
			}
		}
		return area;
	}

	private static class ItemPage extends Screen {
		private final List<ItemStack> items;

		private ItemPage(List<ItemStack> items) {
			super(Component.empty());
			this.items = items;
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor graphics) {
			super.extractRenderState(graphics);
			graphics.fill(0, 0, width, height, 0xFF8B8B8B);
			for (int i = 0; i < items.size(); i++) {
				graphics.item(items.get(i), i % COLUMNS * 17 + 8, i / COLUMNS * 21 + 4);
			}
		}
	}
}
