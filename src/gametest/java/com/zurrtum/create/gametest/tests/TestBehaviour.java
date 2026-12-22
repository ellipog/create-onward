package com.zurrtum.create.gametest.tests;

import static com.zurrtum.create.gametest.CreateGameTestHelper.FIVE_SECONDS;
import static com.zurrtum.create.gametest.CreateGameTestHelper.TEN_SECONDS;

import com.mojang.authlib.GameProfile;
import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.decoration.copycat.CopycatBlockEntity;
import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlock;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.logistics.itemHatch.ItemHatchBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.utility.BlockHelper;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;

import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Things NeoForge asks a block, a fluid or an item about and the vanilla game doesn't.
 */
public class TestBehaviour extends CreateGameTests {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);

	@GameTest
	public static void copycatDropsLikeItsMaterial(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		BlockPos iron = CENTER;
		BlockPos planks = CENTER.east(2);
		placeCopycat(helper, iron, AllBlocks.COPYCAT_PANEL, Blocks.IRON_BLOCK);
		placeCopycat(helper, planks, AllBlocks.COPYCAT_STEP, Blocks.OAK_PLANKS);
		player.gameMode.destroyBlock(helper.absolutePos(iron));
		player.gameMode.destroyBlock(helper.absolutePos(planks));
		helper.assertItemEntityNotPresent(AllItems.COPYCAT_PANEL);
		helper.assertItemEntityPresent(AllItems.COPYCAT_STEP);

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		placeCopycat(helper, iron, AllBlocks.COPYCAT_PANEL, Blocks.IRON_BLOCK);
		player.gameMode.destroyBlock(helper.absolutePos(iron));
		helper.assertItemEntityPresent(AllItems.COPYCAT_PANEL);
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void cardboardBurns(CreateGameTestHelper helper) {
		for (Block block : new Block[]{AllBlocks.CARDBOARD_BLOCK, AllBlocks.BOUND_CARDBOARD_BLOCK}) {
			helper.setBlock(CENTER, block);
			boolean burns = BaseFireBlock.getState(helper.getLevel(), helper.absolutePos(CENTER.above(2).north()))
				.getValue(FireBlock.SOUTH);
			helper.assertFalse(burns, "Fire sticks to air");
			helper.setBlock(CENTER.above(2), block);
			burns = BaseFireBlock.getState(helper.getLevel(), helper.absolutePos(CENTER.above(2).north()))
				.getValue(FireBlock.SOUTH);
			helper.assertTrue(burns, "Fire doesn't stick to " + block);
			helper.setBlock(CENTER.above(2), Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = FIVE_SECONDS)
	public static void eggFeedsBlazeBurner(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.BLAZE_BURNER.defaultBlockState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
		Vec3 above = helper.absoluteVec(Vec3.atCenterOf(CENTER.above(2)));
		helper.getLevel().addFreshEntity(new ThrownEgg(
			helper.getLevel(), above.x, above.y, above.z, new ItemStack(Items.EGG)
		));
		helper.succeedWhen(() -> {
			helper.assertBlockProperty(CENTER, BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.FADING);
			helper.assertEntityNotPresent(EntityTypes.EGG);
		});
	}

	@GameTest(maxTicks = FIVE_SECONDS)
	public static void waterPutsOutBurners(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.LIT_BLAZE_BURNER);
		helper.setBlock(CENTER.east(), AllBlocks.LIT_BLAZE_BURNER);
		Vec3 above = helper.absoluteVec(Vec3.atCenterOf(CENTER.above(2)));
		helper.getLevel().addFreshEntity(new ThrownSplashPotion(
			helper.getLevel(),
			above.x,
			above.y,
			above.z,
			PotionContents.createItemStack(Items.SPLASH_POTION, Potions.WATER)
		));
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(AllBlocks.BLAZE_BURNER, CENTER);
			// Only the block that was hit and the ones around the potion are reached
			helper.assertBlockPresent(AllBlocks.LIT_BLAZE_BURNER, CENTER.east());
		});
	}

	@GameTest
	public static void itemHatchWorksWhileSneaking(CreateGameTestHelper helper) {
		helper.setBlock(CENTER.south(), Blocks.BARREL);
		helper.setBlock(CENTER, AllBlocks.ITEM_HATCH.defaultBlockState()
			.setValue(ItemHatchBlock.FACING, Direction.SOUTH));
		ServerPlayer player = joinInSurvival(helper);
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
		player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 3));
		use(helper, player, CENTER);
		helper.assertContainerContains(CENTER.south(), new ItemStack(Items.DIAMOND, 3));
		helper.assertTrue(player.getMainHandItem().is(Items.DIRT), "The item in hand is gone");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void lecternControllerCanBeUsedWithAController(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, Blocks.LECTERN);
		ServerPlayer player = joinInSurvival(helper);
		Vec3 inFront = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER.north()));
		player.snapTo(inFront.x, inFront.y, inFront.z);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.LINKED_CONTROLLER));
		use(helper, player, CENTER);
		helper.assertBlockPresent(AllBlocks.LECTERN_CONTROLLER, CENTER);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.LINKED_CONTROLLER));
		use(helper, player, CENTER);
		boolean used = helper.getBlockEntity(AllBlockEntityTypes.LECTERN_CONTROLLER, CENTER).isUsedBy(player);
		leave(player);
		helper.assertTrue(used, "The lectern ignored the player");
		helper.succeed();
	}

	@GameTest(maxTicks = TEN_SECONDS)
	public static void honeyCarriesAndDrowns(CreateGameTestHelper helper) {
		pit(helper, CENTER, AllBlocks.HONEY);
		pit(helper, CENTER.east(3), AllBlocks.CHOCOLATE);
		ItemEntity item = helper.spawnItem(CENTER.below(), new ItemStack(Items.DIAMOND));
		item.setDeltaMovement(Vec3.ZERO);
		Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, CENTER.east(3).below());
		double surface = helper.absolutePos(CENTER).getY() + 0.5;
		helper.succeedWhen(() -> {
			helper.assertTrue(item.getY() > surface, "The item doesn't float");
			helper.assertTrue(pig.getAirSupply() < pig.getMaxAirSupply(), "The pig can breathe");
		});
	}

	@GameTest
	public static void honeyIsNotWater(CreateGameTestHelper helper) {
		pit(helper, CENTER, AllBlocks.HONEY);
		helper.setBlock(CENTER.north(), Blocks.CONCRETE_POWDER.red());
		helper.assertBlockPresent(Blocks.CONCRETE_POWDER.red(), CENTER.north());
		helper.assertFalse(AllFluids.HONEY.defaultFluidState().is(FluidTags.WATER), "Honey is water");
		helper.assertFalse(AllFluids.CHOCOLATE.defaultFluidState().is(FluidTags.WATER), "Chocolate is water");
		helper.succeed();
	}

	@GameTest
	public static void mobsKnowWhereTheyWalk(CreateGameTestHelper helper) {
		Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, CENTER.above(4));
		pit(helper, CENTER, AllBlocks.HONEY);
		assertPathType(helper, pig, CENTER.below(), PathType.WATER);
		helper.setBlock(CENTER, AllBlocks.SEAT.red());
		assertPathType(helper, pig, CENTER, PathType.RAIL);
		helper.setBlock(CENTER, AllBlocks.TRACK);
		assertPathType(helper, pig, CENTER, PathType.RAIL);
		helper.setBlock(CENTER, AllBlocks.FAKE_TRACK);
		assertPathType(helper, pig, CENTER, PathType.DAMAGING);
		helper.succeed();
	}

	@GameTest(maxTicks = TEN_SECONDS)
	public static void deployerMakesCasings(CreateGameTestHelper helper) {
		BlockPos deployer = CENTER.above(2);
		helper.setBlock(CENTER, Blocks.STRIPPED_OAK_LOG);
		helper.setBlock(deployer, AllBlocks.DEPLOYER.defaultBlockState()
			.setValue(DeployerBlock.FACING, Direction.DOWN)
			.setValue(DeployerBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(deployer.east(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
			.setValue(DirectionalKineticBlock.FACING, Direction.WEST));
		helper.runAfterDelay(5, () -> {
			DeployerBlockEntity be = helper.getBlockEntity(AllBlockEntityTypes.DEPLOYER, deployer);
			be.getPlayer().cast()
				.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.ANDESITE_ALLOY, 2));
		});
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(AllBlocks.ANDESITE_CASING, CENTER);
			DeployerBlockEntity be = helper.getBlockEntity(AllBlockEntityTypes.DEPLOYER, deployer);
			helper.assertValueEqual(be.getPlayer().cast().getMainHandItem().getCount(), 1, "alloy left");
		});
	}

	@GameTest
	public static void toolDecidesAboutExperience(CreateGameTestHelper helper) {
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(
			helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.SILK_TOUCH), 1
		);
		BlockPos pos = helper.absolutePos(CENTER);
		helper.setBlock(CENTER, Blocks.DIAMOND_ORE);
		BlockHelper.destroyBlockAs(helper.getLevel(), pos, null, pickaxe, 0, stack -> {
		});
		helper.assertEntityNotPresent(EntityTypes.EXPERIENCE_ORB);
		helper.setBlock(CENTER, Blocks.DIAMOND_ORE);
		BlockHelper.destroyBlockAs(helper.getLevel(), pos, null, ItemStack.EMPTY, 0, stack -> {
		});
		helper.assertEntityPresent(EntityTypes.EXPERIENCE_ORB);
		helper.setBlock(CENTER, Blocks.INFESTED_STONE);
		BlockHelper.destroyBlockAs(helper.getLevel(), pos, null, pickaxe, 0, stack -> {
		});
		helper.assertEntityPresent(EntityTypes.SILVERFISH);
		helper.succeed();
	}

	private static void placeCopycat(CreateGameTestHelper helper, BlockPos pos, Block copycat, Block material) {
		helper.setBlock(pos, copycat);
		CopycatBlockEntity be = helper.getBlockEntity(AllBlockEntityTypes.COPYCAT, pos);
		be.setMaterial(material.defaultBlockState());
	}

	/**
	 * A glass tube with two blocks of a fluid, the upper one at the position.
	 */
	private static void pit(CreateGameTestHelper helper, BlockPos pos, Block fluid) {
		for (BlockPos layer : new BlockPos[]{pos, pos.below()}) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(layer.relative(side), Blocks.GLASS);
			}
		}
		helper.setBlock(pos.below(2), Blocks.GLASS);
		helper.setBlock(pos.below(), fluid);
		helper.setBlock(pos, fluid);
	}

	private static void assertPathType(CreateGameTestHelper helper, Mob mob, BlockPos pos, PathType expected) {
		PathType type = WalkNodeEvaluator.getPathTypeStatic(mob, helper.absolutePos(pos));
		helper.assertValueEqual(type, expected, "path type of " + helper.getBlockState(pos));
	}

	private static void use(CreateGameTestHelper helper, ServerPlayer player, BlockPos relative) {
		BlockPos pos = helper.absolutePos(relative);
		player.gameMode.useItemOn(
			player,
			helper.getLevel(),
			player.getMainHandItem(),
			InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)
		);
	}

	private static ServerPlayer joinInSurvival(CreateGameTestHelper helper) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(
			new GameProfile(UUID.randomUUID(), "gearwright-test"),
			false
		);
		ServerPlayer player = new ServerPlayer(
			helper.getLevel().getServer(),
			helper.getLevel(),
			cookie.gameProfile(),
			cookie.clientInformation()
		);
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER.above()));
		player.snapTo(position.x, position.y, position.z);
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}
}
