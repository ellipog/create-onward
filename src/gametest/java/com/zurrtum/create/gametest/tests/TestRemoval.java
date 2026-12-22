package com.zurrtum.create.gametest.tests;

import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.decoration.bracket.BracketBlock;
import com.zurrtum.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.crafter.ConnectedInputHandler;
import com.zurrtum.create.content.kinetics.crafter.CrafterHelper;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.DepotBehaviour;
import com.zurrtum.create.content.logistics.tableCloth.TableClothBlock;
import com.zurrtum.create.content.redstone.analogLever.AnalogLeverBlock;
import com.zurrtum.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.zurrtum.create.content.trains.track.BezierConnection;
import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackBlockEntity;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * What a block leaves behind when it goes. Its block entity is removed before the block itself hears of it.
 */
public class TestRemoval extends CreateGameTests {
	private static final BlockPos AT = new BlockPos(3, 2, 3);

	private static void bracket(CreateGameTestHelper helper, BlockState block) {
		helper.setBlock(AT, block);
		BlockState bracket = AllBlocks.METAL_BRACKET.defaultBlockState();
		helper.getBehavior(AT, BracketedBlockEntityBehaviour.TYPE).applyBracket(bracket);
		helper.assertTrue(bracket.getBlock() instanceof BracketBlock, "a bracket");
		helper.destroyBlock(AT);
		helper.assertItemEntityCountIs(AllItems.METAL_BRACKET, AT, 2, 1);
		helper.succeed();
	}

	@GameTest
	public static void shaftDropsItsBracket(CreateGameTestHelper helper) {
		bracket(helper, AllBlocks.SHAFT.defaultBlockState());
	}

	@GameTest
	public static void pipeDropsItsBracket(CreateGameTestHelper helper) {
		bracket(helper, AllBlocks.FLUID_PIPE.defaultBlockState());
	}

	@GameTest
	public static void glassPipeDropsItsBracket(CreateGameTestHelper helper) {
		bracket(helper, AllBlocks.GLASS_FLUID_PIPE.defaultBlockState());
	}

	@GameTest
	public static void crafterDropsWhatItHolds(CreateGameTestHelper helper) {
		BlockState crafter = AllBlocks.MECHANICAL_CRAFTER.defaultBlockState()
			.setValue(MechanicalCrafterBlock.HORIZONTAL_FACING, Direction.NORTH);
		BlockPos east = AT.east();
		helper.setBlock(AT, crafter);
		helper.setBlock(east, crafter);
		MechanicalCrafterBlockEntity be = helper.getBlockEntity(AllBlockEntityTypes.MECHANICAL_CRAFTER, AT);
		be.covered = true;
		be.getInventory().setStack(new ItemStack(Items.IRON_INGOT));
		ConnectedInputHandler.toggleConnection(helper.getLevel(), helper.absolutePos(AT), helper.absolutePos(east));
		helper.assertTrue(
			CrafterHelper.areCraftersConnected(helper.getLevel(), helper.absolutePos(AT), helper.absolutePos(east)),
			"the crafters connect"
		);
		helper.destroyBlock(AT);
		helper.assertItemEntityCountIs(Items.IRON_INGOT, AT, 2, 1);
		helper.assertItemEntityCountIs(AllItems.CRAFTER_SLOT_COVER, AT, 2, 1);
		helper.setBlock(AT, crafter);
		helper.assertFalse(
			CrafterHelper.areCraftersConnected(helper.getLevel(), helper.absolutePos(AT), helper.absolutePos(east)),
			"the crafters stay connected"
		);
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public static void analogLeverTurnsItsBlockOff(CreateGameTestHelper helper) {
		BlockPos lamp = AT.below().west();
		helper.setBlock(AT.below(), Blocks.STONE);
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		helper.setBlock(AT, AllBlocks.ANALOG_LEVER.defaultBlockState().setValue(AnalogLeverBlock.FACE, AttachFace.FLOOR));
		AnalogLeverBlockEntity lever = helper.getBlockEntity(AllBlockEntityTypes.ANALOG_LEVER, AT);
		lever.changeState(false);
		helper.runAfterDelay(20, () -> {
			helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
			helper.destroyBlock(AT);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false);
			helper.succeed();
		});
	}

	@GameTest
	public static void tableClothLosesItsBlockEntity(CreateGameTestHelper helper) {
		helper.setBlock(AT, AllBlocks.ANDESITE_TABLE_CLOTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
		helper.useBlock(AT, player);
		helper.assertBlockProperty(AT, TableClothBlock.HAS_BE, true);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(AT, player);
		helper.assertTrue(player.getMainHandItem().is(Items.APPLE), "the apple comes back");
		helper.assertBlockProperty(AT, TableClothBlock.HAS_BE, false);
		helper.assertTrue(
			helper.getLevel().getBlockEntity(helper.absolutePos(AT)) == null,
			"the block entity is gone"
		);
		helper.succeed();
	}

	// As /setblock and /fill take a block away
	private static void takeAway(CreateGameTestHelper helper, BlockPos pos) {
		helper.getLevel().setBlock(
			helper.absolutePos(pos),
			Blocks.AIR.defaultBlockState(),
			Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS
		);
	}

	private static FluidTankBlockEntity tank(CreateGameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(AllBlockEntityTypes.FLUID_TANK, pos);
	}

	@GameTest(maxTicks = 60)
	public static void tankPartsWhereACommandTakesItsMiddle(CreateGameTestHelper helper) {
		for (int y = 0; y < 3; y++) {
			helper.setBlock(AT.above(y), AllBlocks.FLUID_TANK);
		}
		helper.runAfterDelay(10, () -> {
			helper.assertValueEqual(tank(helper, AT).getHeight(), 3, "height of the whole tank");
			takeAway(helper, AT.above());
		});
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(tank(helper, AT).getHeight(), 1, "height of what's below");
			helper.assertTrue(tank(helper, AT.above(2)).isController(), "what's above is still part of the tank");
			helper.assertValueEqual(tank(helper, AT.above(2)).getHeight(), 1, "height of what's above");
			helper.succeed();
		});
	}

	@GameTest
	public static void nothingDropsWhereACommandTakesADepot(CreateGameTestHelper helper) {
		helper.setBlock(AT, AllBlocks.DEPOT);
		helper.getBehavior(AT, DepotBehaviour.TYPE).setHeldItem(new TransportedItemStack(new ItemStack(Items.APPLE)));
		takeAway(helper, AT);
		helper.assertItemEntityNotPresent(Items.APPLE);
		helper.succeed();
	}

	@GameTest
	public static void trackLosesItsBlockEntityWithItsCurve(CreateGameTestHelper helper) {
		BlockPos far = AT.east(2);
		BlockState track = AllBlocks.TRACK.defaultBlockState().setValue(TrackBlock.HAS_BE, true);
		helper.setBlock(AT, track);
		helper.setBlock(far, track);
		TrackBlockEntity near = helper.getBlockEntity(AllBlockEntityTypes.TRACK, AT);
		near.removeConnection(helper.absolutePos(far));
		helper.assertBlockProperty(AT, TrackBlock.HAS_BE, false);
		helper.assertTrue(
			helper.getLevel().getBlockEntity(helper.absolutePos(AT)) == null,
			"the block entity is gone"
		);
		helper.succeed();
	}
}
