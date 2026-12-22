package com.zurrtum.create.gametest.tests;

import static com.zurrtum.create.gametest.CreateGameTestHelper.FIVE_SECONDS;
import static com.zurrtum.create.gametest.CreateGameTestHelper.TEN_SECONDS;

import com.mojang.authlib.GameProfile;
import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.AllHandle;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.equipment.potatoCannon.PotatoProjectileBlockHitAction;
import com.zurrtum.create.api.registry.SimpleRegistry;
import com.zurrtum.create.content.decoration.copycat.CopycatBlockEntity;
import com.zurrtum.create.content.equipment.potatoCannon.AllPotatoProjectileBlockHitActions.PlantCrop;
import com.zurrtum.create.content.equipment.symmetryWand.mirror.PlaneMirror;
import com.zurrtum.create.content.equipment.toolbox.ToolboxBlockEntity;
import com.zurrtum.create.content.equipment.toolbox.ToolboxInventory;
import com.zurrtum.create.content.fluids.drain.ItemDrainBlockEntity;
import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlock;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.simpleRelays.ShaftBlock;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.itemHatch.ItemHatchBlock;
import com.zurrtum.create.content.logistics.packager.repackager.PackageRepackageHelper;
import com.zurrtum.create.content.logistics.stockTicker.PackageOrder;
import com.zurrtum.create.content.logistics.vault.ItemVaultBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.foundation.utility.BlockHelper;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import com.zurrtum.create.impl.registry.TagProviderImpl;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import com.zurrtum.create.infrastructure.items.CombinedInvWrapper;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.packet.c2s.ChainConveyorConnectionPacket;
import com.zurrtum.create.infrastructure.packet.c2s.ChainPackageInteractionPacket;

import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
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
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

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

	@GameTest
	public static void sandpaperOnlyCleansCopper(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.SAND_PAPER));
		assertUsedOn(helper, player, Blocks.OAK_LOG, Blocks.OAK_LOG);
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 0, "wear");
		assertUsedOn(helper, player, Blocks.COPPER_BLOCK.weathering().exposed(), Blocks.COPPER_BLOCK.weathering().unaffected());
		assertUsedOn(helper, player, Blocks.COPPER_BLOCK.waxed().exposed(), Blocks.COPPER_BLOCK.weathering().exposed());
		assertUsedOn(
			helper,
			player,
			AllBlocks.COPPER_SHINGLES.weathering().exposed(),
			AllBlocks.COPPER_SHINGLES.weathering().unaffected()
		);
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 3, "wear");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void potatoCannonPlantsCrops(CreateGameTestHelper helper) {
		BlockPos stone = CENTER.east();
		helper.setBlock(CENTER, Blocks.FARMLAND);
		helper.setBlock(stone, Blocks.STONE);
		PotatoProjectileBlockHitAction plant = new PlantCrop(Blocks.POTATOES);
		ItemStack potato = new ItemStack(Items.POTATO);
		helper.assertTrue(plant.execute(helper.getLevel(), potato, hit(helper, CENTER, Direction.UP)), "Not planted");
		helper.assertBlockPresent(Blocks.POTATOES, CENTER.above());
		helper.assertFalse(plant.execute(helper.getLevel(), potato, hit(helper, stone, Direction.UP)), "Potato is gone");
		helper.assertBlockPresent(Blocks.AIR, stone.above());
		helper.succeed();
	}

	@GameTest
	public static void wandMirrorsTheExactState(CreateGameTestHelper helper) {
		ServerPlayer player = joinWithWand(helper);
		player.setYRot(0);
		helper.setBlock(CENTER.south(), Blocks.STONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_STAIRS, 3));
		click(helper, player, CENTER.south(), Direction.UP);
		helper.assertBlockProperty(CENTER.south().above(), StairBlock.FACING, Direction.SOUTH);
		helper.assertBlockProperty(CENTER.north().above(), StairBlock.FACING, Direction.NORTH);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "stairs left");

		helper.setBlock(CENTER.south().above(), Blocks.AIR);
		helper.setBlock(CENTER.north().above(), Blocks.STONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_SLAB, 3));
		click(helper, player, CENTER.south(), Direction.UP);
		helper.assertBlockPresent(Blocks.OAK_SLAB, CENTER.south().above());
		helper.assertBlockPresent(Blocks.STONE, CENTER.north().above());
		helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "slabs left");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void wandMirrorsAssistedPlacement(CreateGameTestHelper helper) {
		ServerPlayer player = joinWithWand(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.SHAFT, 3));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AllItems.EXTENDO_GRIP));
		helper.setBlock(CENTER.south(), AllBlocks.SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS, Direction.Axis.X));
		click(helper, player, CENTER.south(), Direction.EAST);
		helper.assertBlockProperty(CENTER.south().east(), ShaftBlock.AXIS, Direction.Axis.X);
		helper.assertBlockProperty(CENTER.north().east(), ShaftBlock.AXIS, Direction.Axis.X);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "shafts left");

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.WRENCH));
		player.setShiftKeyDown(true);
		click(helper, player, CENTER.south().east(), Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, CENTER.south().east());
		helper.assertBlockPresent(Blocks.AIR, CENTER.north().east());
		helper.assertTrue(player.getOffhandItem().getDamageValue() > 1, "The extendo grip isn't worn");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void drainTellsClientsAboutTheFluid(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.ITEM_DRAIN);
		ItemDrainBlockEntity drain = helper.getBlockEntity(AllBlockEntityTypes.ITEM_DRAIN, CENTER);
		drain.setHeldItem(new TransportedItemStack(new ItemStack(Items.HONEY_BOTTLE)), Direction.NORTH);
		drain.processingTicks = 10;
		String fluid = drain.getUpdateTag(helper.getLevel().registryAccess()).getCompoundOrEmpty("ProcessedFluid")
			.getStringOr("id", "");
		helper.assertValueEqual(fluid, "create:honey", "fluid");
		helper.succeed();
	}

	@GameTest
	public static void tagProvidersFollowReloads(CreateGameTestHelper helper) {
		int[] lookups = {0};
		SimpleRegistry<Item, String> registry = SimpleRegistry.create();
		registry.registerProvider(new TagProviderImpl<>(
			ItemTags.LOGS, item -> {
			lookups[0]++;
			return BuiltInRegistries.ITEM.wrapAsHolder(item);
		}, "log"
		));
		helper.assertValueEqual(registry.get(Items.OAK_LOG), "log", "value");
		helper.assertValueEqual(registry.get(Items.OAK_LOG), "log", "value");
		helper.assertValueEqual(lookups[0], 1, "lookups");
		Map<TagKey<Item>, List<Holder<Item>>> tags = BuiltInRegistries.ITEM.listTags()
			.collect(Collectors.toMap(HolderSet.Named::key, tag -> tag.stream().toList()));
		BuiltInRegistries.ITEM.prepareTagReload(new TagLoader.LoadResult<>(Registries.ITEM, tags)).apply();
		helper.assertValueEqual(registry.get(Items.OAK_LOG), "log", "value");
		helper.assertValueEqual(lookups[0], 2, "lookups");
		helper.succeed();
	}

	private static void assertUsedOn(CreateGameTestHelper helper, ServerPlayer player, Block before, Block after) {
		helper.setBlock(CENTER, before);
		use(helper, player, CENTER);
		helper.assertBlockPresent(after, CENTER);
	}

	/**
	 * A player with a wand of symmetry in the hotbar that mirrors north and south of the center.
	 */
	private static ServerPlayer joinWithWand(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		ItemStack wand = new ItemStack(AllItems.WAND_OF_SYMMETRY);
		wand.set(
			AllDataComponents.SYMMETRY_WAND,
			new PlaneMirror(Vec3.atLowerCornerOf(helper.absolutePos(CENTER)))
		);
		wand.set(AllDataComponents.SYMMETRY_WAND_ENABLE, true);
		player.getInventory().setItem(8, wand);
		return player;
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
		click(helper, player, relative, Direction.NORTH);
	}

	// What's used in the tick it came in has no pipes' flows and no player of its own yet.
	@GameTest
	public static void blocksAreUsedBeforeTheirFirstTick(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		helper.setBlock(CENTER, AllBlocks.FLUID_PIPE.defaultBlockState());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.WRENCH));
		click(helper, player, CENTER, Direction.NORTH);
		helper.assertBlockPresent(AllBlocks.GLASS_FLUID_PIPE, CENTER);

		helper.setBlock(CENTER, AllBlocks.DEPLOYER.defaultBlockState().setValue(DeployerBlock.FACING, Direction.DOWN));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
		click(helper, player, CENTER, Direction.DOWN);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "The deployer didn't take it");
		leave(player);
		helper.succeed();
	}

	static void click(CreateGameTestHelper helper, ServerPlayer player, BlockPos relative, Direction face) {
		player.gameMode.useItemOn(
			player,
			helper.getLevel(),
			player.getMainHandItem(),
			InteractionHand.MAIN_HAND,
			hit(helper, relative, face)
		);
	}

	// What's taken in an exact amount comes out of each part it was counted in.
	@GameTest(maxTicks = FIVE_SECONDS)
	public static void exactAmountsAreTakenOnce(CreateGameTestHelper helper) {
		BlockPos vault = new BlockPos(2, 2, 3);
		for (int i = 0; i < 3; i++) {
			helper.setBlock(vault.east(i), AllBlocks.ITEM_VAULT.defaultBlockState().setValue(ItemVaultBlock.HORIZONTAL_AXIS, Direction.Axis.X));
		}
		helper.runAfterDelay(10, () -> {
			Container inventory = ItemHelper.getInventory(helper.getLevel(), helper.absolutePos(vault), null);
			int part = inventory.getContainerSize() / 3;
			takeSixtyFour(helper, inventory, part, part * 2);
			takeSixtyFour(helper, new CombinedInvWrapper(new SimpleContainer(2), new SimpleContainer(2), new SimpleContainer(2)), 2, 4);
			helper.succeed();
		});
	}

	private static void takeSixtyFour(CreateGameTestHelper helper, Container inventory, int second, int third) {
		inventory.setItem(second, new ItemStack(Items.DIAMOND, 40));
		inventory.setItem(third, new ItemStack(Items.DIAMOND, 40));
		ItemStack taken = inventory.preciseExtract(stack -> stack.is(Items.DIAMOND), 64);
		helper.assertValueEqual(taken.getCount(), 64, "diamonds taken");
		helper.assertValueEqual(inventory.countItem(Items.DIAMOND), 16, "diamonds left");
		helper.assertTrue(inventory.preciseExtract(stack -> stack.is(Items.DIAMOND), 64).isEmpty(), "Too few were taken");
		helper.assertValueEqual(inventory.countItem(Items.DIAMOND), 16, "diamonds left");
		inventory.clearContent();
		inventory.setItem(0, new ItemStack(Items.DIAMOND, 40));
		inventory.setItem(second, new ItemStack(Items.DIAMOND, 40));
		inventory.setItem(third, new ItemStack(Items.DIAMOND, 40));
		taken = inventory.extract(stack -> stack.is(Items.DIAMOND), 64);
		helper.assertValueEqual(taken.getCount(), 64, "diamonds taken");
		helper.assertValueEqual(inventory.countItem(Items.DIAMOND), 56, "diamonds left");
		inventory.clearContent();
	}

	@GameTest(maxTicks = FIVE_SECONDS)
	public static void toolboxGivesWhatItHas(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.TOOLBOX.brown().defaultBlockState());
		ToolboxInventory inventory = helper.getBlockEntity(CENTER, ToolboxBlockEntity.class).inventory;
		inventory.setItem(0, new ItemStack(Items.STICK, 5));
		inventory.setItem(1, new ItemStack(Items.STICK, 2));
		inventory.setItem(3, new ItemStack(Items.STICK, 1));
		helper.assertValueEqual(inventory.takeFromCompartment(64, 0, true).getCount(), 8, "sticks it says it has");
		helper.assertValueEqual(inventory.takeFromCompartment(3, 0, false).getCount(), 3, "sticks taken");
		helper.assertValueEqual(inventory.countItem(Items.STICK), 5, "sticks left");
		helper.assertValueEqual(inventory.takeFromCompartment(64, 0, false).getCount(), 5, "sticks taken after that");
		helper.assertValueEqual(inventory.countItem(Items.STICK), 0, "sticks left at the end");
		helper.succeed();
	}

	@GameTest(maxTicks = FIVE_SECONDS)
	public static void repackagerMakesOnlyWhatItHas(CreateGameTestHelper helper) {
		List<BigItemStack> pattern = List.of(
			new BigItemStack(new ItemStack(Items.STICK), 1),
			new BigItemStack(new ItemStack(Items.DIAMOND), 1)
		);
		helper.assertValueEqual(repackaged(pattern, 3, 1), List.of(1, 3, 1), "crafts, sticks, diamonds of a short order");
		helper.assertValueEqual(repackaged(pattern, 2, 0), List.of(0, 2, 0), "crafts, sticks, diamonds without diamonds");
		helper.succeed();
	}

	// An order for two crafts, repackaged with this many of each: how many boxes are for a craft, and what's in all of them.
	private static List<Integer> repackaged(List<BigItemStack> pattern, int sticks, int diamonds) {
		ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
		contents.setItem(0, new ItemStack(Items.STICK, sticks));
		contents.setItem(1, new ItemStack(Items.DIAMOND, diamonds));
		ItemStack box = PackageItem.containing(contents);
		PackageOrderWithCrafts order = new PackageOrderWithCrafts(
			new PackageOrder(pattern),
			List.of(new PackageOrderWithCrafts.CraftingEntry(new PackageOrder(pattern), 2))
		);
		PackageItem.setOrder(box, 7, 0, true, 0, true, order);
		PackageRepackageHelper helper = new PackageRepackageHelper();
		int id = helper.addPackageFragment(box);
		int crafts = 0;
		int[] found = new int[2];
		for (BigItemStack made : helper.repack(id, RandomSource.create(1))) {
			if (made.count < 1) {
				return List.of(-1, -1, -1);
			}
			ItemStackHandler inside = PackageItem.getContents(made.stack);
			if (inside.getItem(0).is(Items.STICK) && inside.getItem(1).is(Items.DIAMOND)) {
				crafts += made.count;
			}
			for (int slot = 0; slot < inside.getContainerSize(); slot++) {
				ItemStack stack = inside.getItem(slot);
				if (stack.is(Items.STICK)) {
					found[0] += stack.getCount() * made.count;
				} else if (stack.is(Items.DIAMOND)) {
					found[1] += stack.getCount() * made.count;
				}
			}
		}
		return List.of(crafts, found[0], found[1]);
	}

	@GameTest(maxTicks = FIVE_SECONDS)
	public static void chainsArePaidForOnce(CreateGameTestHelper helper) {
		BlockPos first = CENTER.above();
		BlockPos second = first.east(3);
		helper.setBlock(first, AllBlocks.CHAIN_CONVEYOR.defaultBlockState());
		helper.setBlock(second, AllBlocks.CHAIN_CONVEYOR.defaultBlockState());
		helper.runAfterDelay(5, () -> payForChains(helper, first, second));
	}

	private static void payForChains(CreateGameTestHelper helper, BlockPos first, BlockPos second) {
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		inventory.setItem(0, new ItemStack(Items.IRON_CHAIN, 64));
		inventory.setItem(1, new ItemStack(Items.DIRT, 64));
		BlockPos from = helper.absolutePos(first);
		BlockPos to = helper.absolutePos(second);
		ItemStack chain = new ItemStack(Items.IRON_CHAIN);

		AllHandle.onChainConveyorConnection(player.connection, new ChainConveyorConnectionPacket(from, to, chain, false));
		helper.assertValueEqual(inventory.countItem(Items.IRON_CHAIN), 64, "chains after taking off nothing");
		AllHandle.onChainConveyorConnection(player.connection, new ChainConveyorConnectionPacket(from, to, new ItemStack(Items.DIRT), true));
		helper.assertValueEqual(inventory.countItem(Items.DIRT), 64, "dirt after paying with it");
		AllHandle.onChainConveyorConnection(player.connection, new ChainConveyorConnectionPacket(from, to, chain, true));
		int left = inventory.countItem(Items.IRON_CHAIN);
		helper.assertTrue(left < 64, "connecting took no chains");
		AllHandle.onChainConveyorConnection(player.connection, new ChainConveyorConnectionPacket(from, to, chain, true));
		helper.assertValueEqual(inventory.countItem(Items.IRON_CHAIN), left, "chains after connecting again");

		ChainConveyorBlockEntity conveyor = helper.getBlockEntity(first, ChainConveyorBlockEntity.class);
		inventory.setSelectedSlot(1);
		AllHandle.onChainPackageInteraction(player.connection, new ChainPackageInteractionPacket(from, BlockPos.ZERO, 10, false));
		helper.assertValueEqual(inventory.countItem(Items.DIRT), 64, "dirt after hanging it up");
		helper.assertValueEqual(conveyor.getLoopingPackages().size(), 0, "what hangs there");

		AllHandle.onChainConveyorConnection(player.connection, new ChainConveyorConnectionPacket(from, to, chain, false));
		helper.assertValueEqual(inventory.countItem(Items.IRON_CHAIN), 64, "chains after taking them off");
		AllHandle.onChainConveyorConnection(player.connection, new ChainConveyorConnectionPacket(from, to, chain, false));
		helper.assertValueEqual(inventory.countItem(Items.IRON_CHAIN), 64, "chains after taking them off again");
		leave(player);
		helper.succeed();
	}

	static BlockHitResult hit(CreateGameTestHelper helper, BlockPos relative, Direction face) {
		BlockPos pos = helper.absolutePos(relative);
		return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
	}

	static ServerPlayer joinInSurvival(CreateGameTestHelper helper) {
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

	static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}
}
