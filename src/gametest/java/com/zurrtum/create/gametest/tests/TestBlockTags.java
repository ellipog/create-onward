package com.zurrtum.create.gametest.tests;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.Create;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * What vanilla asks tags for that once followed from a block's shape and settings.
 */
public class TestBlockTags extends CreateGameTests {
	private static final BlockPos AT = new BlockPos(3, 2, 3);

	/**
	 * A solid block blocks motion, and one that isn't gives way to water unless it can hold it.
	 */
	@GameTest
	public static void everyBlockIsInTheTagsItsShapeAsksFor(CreateGameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Create.MOD_ID)) {
				continue;
			}
			BlockState state = block.defaultBlockState();
			if (state.isAir()) {
				continue;
			}
			if (state.isSolid() != state.is(BlockTags.BLOCKS_MOTION)) {
				wrong.add(block + " blocks_motion");
			}
			boolean washedAway = !state.isSolid() && !(block instanceof LiquidBlockContainer);
			if (washedAway && !state.is(BlockTags.WASHED_AWAY_BY_FLUIDS)) {
				wrong.add(block + " washed_away_by_fluids");
			}
		}
		helper.assertTrue(wrong.isEmpty(), "not in the right tags: " + wrong);
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public static void casingKeepsRainOutAndSuffocates(CreateGameTestHelper helper) {
		helper.setBlock(AT, AllBlocks.ANDESITE_CASING);
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(AT);
		helper.assertValueEqual(
			level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()),
			pos.getY() + 1,
			"height that stops rain"
		);
		helper.assertTrue(level.getBlockState(pos).isSuffocating(level, pos), "doesn't suffocate");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public static void waterWashesRepeatersAway(CreateGameTestHelper helper) {
		BlockPos water = AT.east();
		for (BlockPos pos : List.of(AT, water)) {
			helper.setBlock(pos.below(), Blocks.STONE);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(pos.relative(side), Blocks.GLASS);
			}
		}
		helper.setBlock(AT, AllBlocks.PULSE_REPEATER);
		helper.setBlock(water, Blocks.WATER);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.WATER, AT);
			helper.assertItemEntityPresent(AllBlocks.PULSE_REPEATER.asItem(), AT, 3);
		});
	}
}
