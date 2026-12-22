package com.zurrtum.create.client.gametest;

import com.zurrtum.create.client.flywheel.api.backend.Backend;
import com.zurrtum.create.client.flywheel.api.backend.BackendManager;
import com.zurrtum.create.client.flywheel.impl.FabricFlwConfig;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Takes screenshots of the test structures with every Flywheel backend, first at rest and then with all levers pulled.
 * Some of them are also built in the Nether, which is lit differently.
 */
public class TestScreenshots extends ClientTest {
	private static final List<String> BACKENDS = List.of("flywheel:off", "flywheel:instancing", "flywheel:indirect");
	private static final Set<String> IN_NETHER = Set.of("brass_mixing", "brass_tunnel_split", "large_waterwheel", "spouting", "steam_engine");
	private static final int ABOVE_NETHER_ROOF = 129;

	private record Placed(BlockPos pos, Vec3i size) {
	}

	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode spectator @a");
		context.runOnClient(client -> client.gui.hud.toggle());
		photograph(context, world, Level.OVERWORLD, FLOOR, "", _ -> true);
		photograph(context, world, Level.NETHER, ABOVE_NETHER_ROOF, "nether-", IN_NETHER::contains);
		context.runOnClient(client -> client.gui.hud.toggle());
	}

	private void photograph(
		ClientGameTestContext context,
		TestSingleplayerContext world,
		ResourceKey<Level> dimension,
		int y,
		String prefix,
		Predicate<String> which
	) {
		Map<String, Placed> structures = world.getServer().computeOnServer(server -> place(server.getLevel(dimension), y, which));
		photograph(context, world, dimension, structures, prefix, "rest");
		world.getServer().runOnServer(server -> structures.values().forEach(placed -> pullLevers(server.getLevel(dimension), placed)));
		context.waitTicks(40);
		photograph(context, world, dimension, structures, prefix, "running");
	}

	private void photograph(
		ClientGameTestContext context,
		TestSingleplayerContext world,
		ResourceKey<Level> dimension,
		Map<String, Placed> structures,
		String prefix,
		String state
	) {
		for (String name : BACKENDS) {
			context.runOnClient(client -> {
				FabricFlwConfig.INSTANCE.client.backend.set(name);
				client.levelExtractor.allChanged();
			});
			context.waitTicks(5);
			String used = context.computeOnClient(client -> Backend.REGISTRY.getIdOrThrow(BackendManager.currentBackend()).toString());
			System.out.println("BACKEND asked " + name + ", got " + used);
			if (!used.equals(name)) {
				continue;
			}
			structures.forEach((structure, placed) -> {
				Vec3i size = placed.size;
				double distance = Math.max(size.getX(), Math.max(size.getY(), size.getZ())) * 0.6 + 2.5;
				world.getServer().runCommand("execute in %s run tp @a %s %s %s 0 40".formatted(
					dimension.identifier(),
					placed.pos.getX() + size.getX() / 2.0,
					placed.pos.getY() + distance,
					placed.pos.getZ() - distance * 0.6
				));
				world.getConnection().waitForClientboundPackets();
				context.waitFor(client -> client.level != null && client.level.dimension() == dimension);
				world.getConnection().waitForChunksRender();
				context.waitTicks(3);
				context.takeScreenshot("structure-" + prefix + structure + "-" + state + "-" + name.replace("flywheel:", ""));
			});
		}
	}

	private static void pullLevers(ServerLevel level, Placed placed) {
		for (BlockPos pos : BlockPos.betweenClosed(placed.pos, placed.pos.offset(placed.size))) {
			BlockState state = level.getBlockState(pos);
			if (state.is(Blocks.LEVER)) {
				((LeverBlock) state.getBlock()).pull(state, level, pos.immutable(), null);
			}
		}
	}

	private static Map<String, Placed> place(ServerLevel level, int y, Predicate<String> which) {
		StructureTemplateManager structures = level.getServer().getStructureTemplateManager();
		Map<String, Placed> placed = new LinkedHashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(0, y, 0);
		int depth = 0;
		for (Identifier id : structures.listTemplates().filter(id -> id.getNamespace().equals("create")).sorted().toList()) {
			String name = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
			if (!which.test(name)) {
				continue;
			}
			StructureTemplate structure = structures.get(id).orElseThrow();
			Vec3i size = structure.getSize();
			if (pos.getX() + size.getX() > 60) {
				pos.set(0, y, pos.getZ() + depth + 8);
				depth = 0;
			}
			structure.placeInWorld(level, pos.immutable(), pos.immutable(), new StructurePlaceSettings(), level.getRandom(), Block.UPDATE_CLIENTS);
			placed.put(name, new Placed(pos.immutable(), size));
			pos.move(size.getX() + 4, 0, 0);
			depth = Math.max(depth, size.getZ());
		}
		return placed;
	}
}
