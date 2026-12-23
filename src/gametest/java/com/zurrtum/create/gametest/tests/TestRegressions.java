package com.zurrtum.create.gametest.tests;

import static com.zurrtum.create.gametest.CreateGameTestHelper.TEN_SECONDS;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

public class TestRegressions extends CreateGameTests {
	// A stock ticker put down with data that has no network could neither be saved nor sent to clients
	@GameTest
	public static void tickerWithoutNetworkKeepsItsOwn(CreateGameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 2, 1);
		helper.setBlock(pos, AllBlocks.STOCK_TICKER);
		BlockEntity ticker = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		var registries = helper.getLevel().registryAccess();
		ticker.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, new CompoundTag()));
		helper.assertTrue(
			ticker.saveWithoutMetadata(registries).read("Freq", UUIDUtil.CODEC).isPresent(),
			"The ticker has no network"
		);
		helper.succeed();
	}

	// https://github.com/Creators-of-Create/Create/issues/9615
	@GameTest(structure = "create:regressions/issue9615_efficient_deployers", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void issue9615_efficientDeployers(CreateGameTestHelper helper) {
		final BlockPos lever = new BlockPos(2, 5, 0);
		final BlockPos goal = new BlockPos(1, 3, 4);
		helper.unpowerLever(lever);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.STAINED_GLASS.lime(), goal));
	}

	// Tests to make sure items don't go under funnels when an inventory is full
	// https://github.com/Creators-of-Create/Create/issues/9334
	@GameTest(structure = "create:regressions/issue9334_belt_funnel_interactions", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void issue9334_beltFunnelInteractions(CreateGameTestHelper helper) {
		BlockPos lever = new BlockPos(6, 3, 1);

		BlockPos[] startBarrels = CreateGameTestHelper.rowAlongAxis(Axis.X, new BlockPos(1, 3, 1), 6, 2);
		BlockPos[] startBelts = CreateGameTestHelper.rowAlongAxis(Axis.X, new BlockPos(1, 2, 2), 6, 2);
		BlockPos[] endStorages = CreateGameTestHelper.rowAlongAxis(Axis.X, new BlockPos(3, 3, 5), 4, 2);

		helper.unpowerLever(lever);
		helper.succeedWhen(() -> {
			helper.assertItemEntityNotPresent(Items.DIAMOND);

			for (BlockPos storage : endStorages) {
				helper.assertContainerContains(storage, Items.DIAMOND);
			}

			for (BlockPos barrel : startBarrels) {
				Object2LongMap<Item> items = helper.getItemContent(barrel);
				helper.assertValueEqual(
					(int) items.getOrDefault(Items.DIAMOND, -1),
					64 * 5,
					"amount of items left in initial storage"
				);
			}

			for (BlockPos belt : startBelts) {
				helper.assertContainerContains(belt, Items.DIAMOND);
			}
		});
	}
}
