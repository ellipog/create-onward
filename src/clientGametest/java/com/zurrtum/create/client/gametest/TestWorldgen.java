package com.zurrtum.create.client.gametest;

import com.zurrtum.create.AllBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Looks for Create's ores and stones in a normal world.
 */
public class TestWorldgen extends ClientTest {
	private static final int RADIUS = 6;

	@Override
	protected TestSingleplayerContext createWorld(ClientGameTestContext context) {
		return context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("1")).create();
	}

	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		find(world, Level.OVERWORLD, List.of(AllBlocks.ZINC_ORE));
		find(world, Level.OVERWORLD, List.of(AllBlocks.DEEPSLATE_ZINC_ORE));
		find(world, Level.OVERWORLD, List.of(AllBlocks.CRIMSITE, AllBlocks.ASURINE, AllBlocks.OCHRUM, AllBlocks.VERIDIUM, AllBlocks.LIMESTONE));
		find(world, Level.NETHER, List.of(AllBlocks.SCORIA, AllBlocks.SCORCHIA));
	}

	private void find(TestSingleplayerContext world, ResourceKey<Level> dimension, List<Block> anyOf) {
		Map<String, Integer> found = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.getLevel(dimension);
			Map<String, Integer> counts = new TreeMap<>();
			for (int x = -RADIUS; x <= RADIUS; x++) {
				for (int z = -RADIUS; z <= RADIUS; z++) {
					LevelChunk chunk = level.getChunk(x, z);
					for (BlockPos pos : BlockPos.betweenClosed(0, level.getMinY(), 0, 15, level.getMaxY(), 15)) {
						BlockState state = chunk.getBlockState(pos);
						if (BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("create")) {
							counts.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), 1, Integer::sum);
						}
					}
				}
			}
			return counts;
		});
		System.out.println("WORLDGEN " + dimension.identifier() + " " + found);
		if (anyOf.stream().noneMatch(block -> found.containsKey(BuiltInRegistries.BLOCK.getKey(block).getPath()))) {
			problem("none of " + anyOf + " in " + dimension.identifier());
		}
	}
}
