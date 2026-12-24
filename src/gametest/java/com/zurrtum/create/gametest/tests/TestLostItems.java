package com.zurrtum.create.gametest.tests;

import static com.zurrtum.create.gametest.CreateGameTestHelper.FIVE_SECONDS;
import static com.zurrtum.create.gametest.CreateGameTestHelper.TEN_SECONDS;
import static com.zurrtum.create.gametest.CreateGameTestHelper.THIRTY_SECONDS;
import static com.zurrtum.create.gametest.tests.TestBehaviour.click;
import static com.zurrtum.create.gametest.tests.TestBehaviour.hit;
import static com.zurrtum.create.gametest.tests.TestBehaviour.joinInSurvival;
import static com.zurrtum.create.gametest.tests.TestBehaviour.leave;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllEntityTypes;
import com.zurrtum.create.AllHandle;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.Create;
import com.zurrtum.create.api.contraption.storage.item.MountedItemStorage;
import com.zurrtum.create.catnip.data.IntAttached;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.actors.seat.SeatBlock;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlock;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.equipment.toolbox.ToolboxInventory;
import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.zurrtum.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.DepotBehaviour;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import com.zurrtum.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.zurrtum.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.zurrtum.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.zurrtum.create.content.logistics.factoryBoard.PanelSlot;
import com.zurrtum.create.content.logistics.factoryBoard.ServerFactoryPanelBehaviour;
import com.zurrtum.create.content.logistics.funnel.BeltFunnelBlock;
import com.zurrtum.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.zurrtum.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.zurrtum.create.content.logistics.packager.PackagerBlock;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packager.repackager.PackageRepackageHelper;
import com.zurrtum.create.content.logistics.stockTicker.PackageOrder;
import com.zurrtum.create.content.logistics.stockTicker.StockKeeperCategoryMenu;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.zurrtum.create.content.logistics.tableCloth.ShoppingListItem;
import com.zurrtum.create.content.logistics.tableCloth.TableClothBlock;
import com.zurrtum.create.content.logistics.tableCloth.TableClothBlockEntity;
import com.zurrtum.create.content.logistics.vault.ItemVaultBlock;
import com.zurrtum.create.content.logistics.vault.ItemVaultBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.station.GlobalPackagePort;
import com.zurrtum.create.content.trains.station.GlobalStation;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.gui.menu.MenuProvider;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import com.zurrtum.create.gametest.TrainLine;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import com.zurrtum.create.infrastructure.component.ShoppingList;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.packet.c2s.ChainConveyorConnectionPacket;
import com.zurrtum.create.infrastructure.packet.c2s.ChainPackageInteractionPacket;
import com.zurrtum.create.infrastructure.packet.c2s.FactoryPanelConnectionPacket;
import com.zurrtum.create.infrastructure.packet.c2s.GhostItemSubmitPacket;
import com.zurrtum.create.infrastructure.packet.c2s.StockKeeperCategoryEditPacket;
import com.zurrtum.create.infrastructure.packet.c2s.StockKeeperCategoryRefundPacket;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Ways items were lost or doubled in Create or in this port.
 */
public class TestLostItems extends CreateGameTests {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);

	// funnels, depots and packages

	@GameTest(maxTicks = TEN_SECONDS)
	public static void funnelGivesAnEjectorWhatFits(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.WEIGHTED_EJECTOR);
		helper.setBlock(CENTER.east(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
			.setValue(DirectionalKineticBlock.FACING, Direction.WEST));
		EjectorBlockEntity ejector = helper.getBlockEntity(AllBlockEntityTypes.WEIGHTED_EJECTOR, CENTER);
		merge(helper, CENTER, "{ScrollValue:10}");
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(ejector.getState() == EjectorBlockEntity.State.CHARGED, "It isn't charged"))
			.thenExecute(() -> {
				// With a signal it keeps what's put on it
				helper.setBlock(CENTER.below(), Blocks.REDSTONE_BLOCK);
				BlockPos chest = CENTER.above().south();
				helper.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
				Container items = helper.itemStorageAt(chest);
				items.setItem(0, new ItemStack(Items.APPLE, 5));
				items.setItem(1, new ItemStack(Items.APPLE, 64));
				helper.setBlock(CENTER.above(), AllBlocks.BRASS_BELT_FUNNEL.defaultBlockState()
					.setValue(BeltFunnelBlock.HORIZONTAL_FACING, Direction.NORTH)
					.setValue(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.PUSHING));
			})
			.thenExecuteAfter(50, () -> {
				int there = helper.getBehavior(CENTER, DepotBehaviour.TYPE).getPresentStackSize();
				helper.assertValueEqual(there, 10, "apples on the ejector");
				helper.assertValueEqual((int) helper.getTotalItems(CENTER.above().south()), 59, "apples in the chest");
			})
			.thenSucceed();
	}

	@GameTest
	public static void depotKeepsWhatIsGivenOntoTheHand(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		helper.setBlock(CENTER, AllBlocks.DEPOT);
		DepotBehaviour depot = helper.getBehavior(CENTER, DepotBehaviour.TYPE);
		depot.setHeldItem(new TransportedItemStack(new ItemStack(Items.GOLD_INGOT, 3)));
		merge(helper, CENTER, "{Inventory:[{id:\"minecraft:iron_ingot\",count:20}]}");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 10));
		click(helper, player, CENTER, Direction.UP);
		helper.assertTrue(depot.getHeldItemStack().is(Items.IRON_INGOT), "The iron isn't on the depot");
		helper.assertValueEqual(depot.getHeldItemStack().getCount(), 30, "iron on the depot");
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 0, "iron the player has");
		helper.assertValueEqual(player.getInventory().countItem(Items.GOLD_INGOT), 3, "gold the player has");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void movingDepotKeepsEveryItem(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		BlockPos depot = CENTER.above(2);
		helper.setBlock(depot, AllBlocks.DEPOT);
		helper.getBehavior(depot, DepotBehaviour.TYPE)
			.setHeldItem(new TransportedItemStack(new ItemStack(Items.IRON_INGOT, 40)));
		MechanicalBearingBlockEntity bearing = assemble(helper, CENTER);
		helper.assertBlockPresent(Blocks.AIR, depot);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 40));
		bearing.getMovedContraption()
			.handlePlayerInteraction(player, BlockPos.ZERO.above(), Direction.UP, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 16, "iron the player has");
		bearing.disassemble();
		helper.assertBlockPresent(AllBlocks.DEPOT, depot);
		helper.assertValueEqual(
			helper.getBehavior(depot, DepotBehaviour.TYPE).getHeldItemStack().getCount(), 64, "iron on the depot"
		);
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void packagesPutDownAndPickedUp(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, Blocks.STONE);
		ServerPlayer player = joinInSurvival(helper);
		player.setGameMode(GameType.CREATIVE);
		player.setItemInHand(InteractionHand.MAIN_HAND, box(Items.APPLE, 5, ""));
		click(helper, player, CENTER, Direction.UP);
		helper.assertValueEqual(lyingAround(helper, Items.APPLE), 5, "apples put down");
		helper.assertTrue(PackageItem.isPackage(player.getMainHandItem()), "It left the creative player's hand");
		click(helper, player, CENTER, Direction.UP);
		helper.assertValueEqual(lyingAround(helper, Items.APPLE), 5, "apples after putting another on top");
		player.getInventory().clearContent();
		PackageEntity entity = helper.getEntitiesBetween(AllEntityTypes.PACKAGE, CENTER, CENTER.above()).getFirst();
		entity.interact(player, InteractionHand.MAIN_HAND, entity.position());
		helper.assertValueEqual(held(player, Items.APPLE), 5, "apples picked up");
		player.setGameMode(GameType.SURVIVAL);
		click(helper, player, CENTER, Direction.UP);
		helper.assertValueEqual(held(player, Items.APPLE), 0, "apples left in survival");
		player.setGameMode(GameType.CREATIVE);
		player.setItemInHand(InteractionHand.MAIN_HAND, box(Items.DIRT, 7, ""));
		player.setShiftKeyDown(true);
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		helper.assertValueEqual(player.getInventory().countItem(Items.DIRT), 7, "dirt from the opened package");
		helper.assertValueEqual(held(player, Items.DIRT), 0, "dirt still in it");
		leave(player);
		helper.succeed();
	}

	// frogports and chain conveyors

	@GameTest
	public static void frogportKeepsWhatIsInItsMouth(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.PACKAGE_FROGPORT);
		String mouth = "{AcceptsPackages:1b,Deposit:0b,AnimatedPackage:{id:\"create:cardboard_package_12x12\",count:1,"
			+ "components:{\"create:package_contents\":[{slot:0,item:{id:\"minecraft:flint\",count:1}}]}}}";
		merge(helper, CENTER, mouth);
		FrogportBlockEntity frogport = helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_FROGPORT, CENTER);
		helper.assertTrue(frogport.isAnimationInProgress(), "It would take another package over the one it loaded with");
		helper.assertTrue(
			frogport.saveWithoutMetadata(helper.getLevel().registryAccess()).contains("AnimatedPackage"),
			"The package isn't saved when it's saved again before it ticks"
		);
		helper.destroyBlock(CENTER);
		helper.assertValueEqual(lyingAround(helper, Items.FLINT), 1, "flint from a frogport that just loaded");

		helper.setBlock(CENTER, AllBlocks.PACKAGE_FROGPORT);
		merge(helper, CENTER, mouth);
		helper.runAfterDelay(3, () -> {
			FrogportBlockEntity second = helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_FROGPORT, CENTER);
			helper.assertTrue(second.animatedPackage != null, "It has no package in its mouth");
			helper.destroyBlock(CENTER);
			helper.assertValueEqual(lyingAround(helper, Items.FLINT), 2, "flint from both frogports");
			helper.succeed();
		});
	}

	@GameTest
	public static void packageStaysWhereNoChainLeadsBack(CreateGameTestHelper helper) {
		BlockPos second = CENTER.east(3);
		ChainConveyorBlockEntity from = conveyor(helper, CENTER);
		ChainConveyorBlockEntity to = conveyor(helper, second);
		helper.runAfterDelay(5, () -> {
			BlockPos offset = new BlockPos(3, 0, 0);
			from.addConnectionTo(helper.absolutePos(second));
			from.setSpeed(16);
			from.tick();
			from.addTravellingPackage(new ChainConveyorPackage(0.5f, box(Items.APPLE, 1, "a")), offset);
			from.setSpeed(-16);
			from.tick();
			int there = from.getTravellingPackages().get(offset).size() + to.getTravellingPackages().size();
			helper.assertValueEqual(there, 1, "packages left after turning the other way");
			helper.succeed();
		});
	}

	@GameTest
	public static void packagesFallFromChainsThatGo(CreateGameTestHelper helper) {
		// One on a chain that isn't there any more
		helper.setBlock(CENTER, AllBlocks.CHAIN_CONVEYOR);
		merge(helper, CENTER, "{TravellingPackages:{Keys:[[I;5,0,0]],Values:[[{Position:1.0f,Item:{"
			+ "id:\"create:cardboard_package_12x12\",count:1,components:{\"create:package_contents\":"
			+ "[{slot:0,item:{id:\"minecraft:flint\",count:1}}]}}}]]}}");
		helper.runAfterDelay(3, () -> {
			helper.destroyBlock(CENTER);
			helper.assertValueEqual(lyingAround(helper, Items.FLINT), 1, "flint from a chain that was gone");

			// One that was hung up in the tick the chain is taken off
			BlockPos second = CENTER.east(3);
			ChainConveyorBlockEntity from = conveyor(helper, CENTER);
			ChainConveyorBlockEntity to = conveyor(helper, second);
			from.addConnectionTo(helper.absolutePos(second));
			to.addConnectionTo(helper.absolutePos(CENTER));
			from.addTravellingPackage(new ChainConveyorPackage(0.5f, box(Items.APPLE, 1, "a")), new BlockPos(3, 0, 0));
			from.removeConnectionTo(helper.absolutePos(second));
			helper.assertValueEqual(lyingAround(helper, Items.APPLE), 1, "apples from the chain that was taken off");
			helper.succeed();
		});
	}

	@GameTest
	public static void chainsAndPackagesAreTakenForSomething(CreateGameTestHelper helper) {
		BlockPos second = CENTER.east(3);
		ChainConveyorBlockEntity from = conveyor(helper, CENTER);
		ChainConveyorBlockEntity to = conveyor(helper, second);
		helper.runAfterDelay(5, () -> {
			ServerPlayer player = joinInSurvival(helper);
			BlockPos at = helper.absolutePos(CENTER);
			BlockPos other = helper.absolutePos(second);
			Inventory inventory = player.getInventory();
			inventory.setItem(0, new ItemStack(Items.IRON_CHAIN, 10));

			// The other end still knows a connection this one lost
			to.addConnectionTo(at);
			AllHandle.onChainConveyorConnection(
				player.connection,
				new ChainConveyorConnectionPacket(at, other, new ItemStack(Items.IRON_CHAIN), true)
			);
			boolean connected = from.connections.contains(other.subtract(at));
			int left = inventory.countItem(Items.IRON_CHAIN);
			helper.assertTrue(connected == left < 10, "Chains were taken for nothing");
			from.addConnectionTo(other);

			// Places it never comes back from, and a chain that isn't there
			from.setSpeed(16);
			BlockPos chain = new BlockPos(3, 0, 0);
			for (float position : new float[]{Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN}) {
				inventory.setItem(0, box(Items.APPLE, 1, "a"));
				AllHandle.onChainPackageInteraction(player.connection, new ChainPackageInteractionPacket(at, chain, position, false));
				AllHandle.onChainPackageInteraction(player.connection, new ChainPackageInteractionPacket(at, BlockPos.ZERO, position, false));
				helper.assertValueEqual(held(player, Items.APPLE), 1, "apples in hand after hanging them at " + position);
			}
			AllHandle.onChainPackageInteraction(player.connection, new ChainPackageInteractionPacket(at, chain, -1.0e6f, false));
			helper.assertValueEqual(held(player, Items.APPLE), 0, "apples in hand after hanging them up");
			float position = from.getTravellingPackages().get(chain).getFirst().chainPosition;
			helper.assertTrue(position >= 0, "The package hangs at " + position);

			// One the client says is there, but the other end isn't connected to
			inventory.setItem(0, box(Items.DIRT, 1, "a"));
			to.connections.clear();
			AllHandle.onChainPackageInteraction(player.connection, new ChainPackageInteractionPacket(other, chain.multiply(-1), 1, false));
			helper.assertValueEqual(held(player, Items.DIRT), 1, "dirt in hand after hanging it on no chain");
			leave(player);
			helper.succeed();
		});
	}

	// filters

	@GameTest
	public static void pastedFilterIsOneFilter(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.SMART_CHUTE);
		ServerFilteringBehaviour filtering = helper.getBehavior(CENTER, ServerFilteringBehaviour.TYPE);
		ServerPlayer player = joinInSurvival(helper);
		player.getInventory().setItem(3, new ItemStack(AllItems.FILTER, 2));
		String clipboard = "{Filter:{id:\"create:filter\",count:50,components:{\"minecraft:custom_name\":\"Ores\","
			+ "\"create:filter_items_blacklist\":true,\"minecraft:container\":[{slot:0,item:{id:\"minecraft:diamond\",count:1}}]}}}";
		helper.assertTrue(paste(helper, filtering, clipboard, player, Direction.UP), "It wasn't pasted");
		helper.assertValueEqual(player.getInventory().countItem(AllItems.FILTER), 1, "filters left");
		assertPlainFilter(helper, filtering.getFilter());
		// Over a filter of the same kind it changes what that one says
		helper.assertTrue(paste(helper, filtering, clipboard, player, Direction.UP), "It wasn't pasted again");
		helper.assertValueEqual(player.getInventory().countItem(AllItems.FILTER), 1, "filters left after that");
		assertPlainFilter(helper, filtering.getFilter());
		leave(player);
		helper.succeed();
	}

	private static void assertPlainFilter(CreateGameTestHelper helper, ItemStack filter) {
		helper.assertValueEqual(filter.getCount(), 1, "filters in the chute");
		helper.assertValueEqual(filter.getHoverName().getString(), "Ores", "name of the filter");
		helper.assertTrue(filter.getOrDefault(AllDataComponents.FILTER_ITEMS_BLACKLIST, false), "It lost what it says");
		helper.assertTrue(filter.get(DataComponents.CONTAINER) == null, "It has a diamond the client made up");
	}

	@GameTest
	public static void refusedFilterStaysWithThePlayer(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		inventory.setItem(3, new ItemStack(AllItems.FILTER, 1));
		// A roller only takes blocks
		helper.setBlock(CENTER, AllBlocks.MECHANICAL_ROLLER);
		ServerFilteringBehaviour roller = helper.getBehavior(CENTER, ServerFilteringBehaviour.TYPE);
		helper.assertFalse(
			paste(helper, roller, "{Filter:{id:\"create:filter\",count:1}}", player, Direction.UP),
			"The roller took a filter"
		);
		helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 1, "filters after pasting one on a roller");

		// It holds one from before. It's given back once something takes its place.
		merge(helper, CENTER, "{Filter:{id:\"create:filter\",count:1}}");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		roller.onShortInteract(player, InteractionHand.MAIN_HAND, Direction.UP, hit(helper, CENTER, Direction.UP));
		helper.assertTrue(roller.getFilter().is(AllItems.FILTER), "The filter is gone from the roller");
		helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 1, "filters after a stick was refused");
		paste(helper, roller, "{Filter:{id:\"minecraft:stick\",count:1}}", player, Direction.UP);
		helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 1, "filters after pasting a stick");

		// A tunnel has no filter on its top
		BlockPos tunnel = CENTER.above();
		helper.setBlock(tunnel, AllBlocks.BRASS_TUNNEL);
		helper.runAfterDelay(2, () -> {
			ServerFilteringBehaviour sides = helper.getBehavior(tunnel, ServerFilteringBehaviour.TYPE);
			paste(helper, sides, "{Filter:{id:\"create:filter\",count:1}}", player, Direction.UP);
			helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 1, "filters after pasting one where there's no room");
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.ATTRIBUTE_FILTER));
			sides.onShortInteract(player, InteractionHand.MAIN_HAND, Direction.UP, hit(helper, tunnel, Direction.UP));
			helper.assertValueEqual(inventory.countItem(AllItems.ATTRIBUTE_FILTER), 1, "filters after putting one where there's no room");
			leave(player);
			helper.succeed();
		});
	}

	@GameTest
	public static void filtersSwapInHand(CreateGameTestHelper helper) {
		helper.setBlock(CENTER, AllBlocks.SMART_CHUTE);
		ServerFilteringBehaviour filtering = helper.getBehavior(CENTER, ServerFilteringBehaviour.TYPE);
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		filtering.setFilter(new ItemStack(AllItems.FILTER));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.FILTER, 2));
		filtering.onShortInteract(player, InteractionHand.MAIN_HAND, Direction.UP, hit(helper, CENTER, Direction.UP));
		helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 2, "filters after swapping one for the same");
		inventory.clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.ATTRIBUTE_FILTER));
		filtering.onShortInteract(player, InteractionHand.MAIN_HAND, Direction.UP, hit(helper, CENTER, Direction.UP));
		helper.assertTrue(filtering.getFilter().is(AllItems.ATTRIBUTE_FILTER), "The other filter isn't in");
		helper.assertValueEqual(filtering.getFilter().getCount(), 1, "filters in the chute");
		helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 1, "filters given back");
		helper.assertValueEqual(inventory.countItem(AllItems.ATTRIBUTE_FILTER), 0, "attribute filters left");
		player.setGameMode(GameType.CREATIVE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.PACKAGE_FILTER));
		filtering.onShortInteract(player, InteractionHand.MAIN_HAND, Direction.UP, hit(helper, CENTER, Direction.UP));
		helper.assertValueEqual(inventory.countItem(AllItems.PACKAGE_FILTER), 1, "filters a creative player has left");
		helper.assertValueEqual(inventory.countItem(AllItems.ATTRIBUTE_FILTER), 1, "attribute filters given back");
		leave(player);
		helper.succeed();
	}

	// shops and orders

	@GameTest(maxTicks = TEN_SECONDS)
	public static void shoppingListPaysNobody(CreateGameTestHelper helper) {
		Shop shop = new Shop(helper);
		shop.items.setItem(0, new ItemStack(Items.IRON_INGOT, 40));
		BlockPos dearCloth = new BlockPos(3, 2, 4);
		BlockPos dear = shop.cloth(dearCloth, Items.DIAMOND, 5);
		BlockPos cheap = shop.cloth(new BlockPos(3, 2, 6), Items.DIRT, 5);
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		helper.runAfterDelay(30, () -> {
			// One for diamonds, minus one for dirt: only the first counts
			inventory.setItem(9, new ItemStack(Items.DIAMOND, 10));
			inventory.setItem(10, new ItemStack(Items.DIRT, 10));
			shop.buy(player, IntAttached.with(1, dear), IntAttached.with(-1, cheap));
			helper.assertValueEqual(inventory.countItem(Items.DIRT), 10, "dirt after a list with less than nothing");
			helper.assertValueEqual(inventory.countItem(Items.DIAMOND), 5, "diamonds after a list with less than nothing");
			// What it costs is more than can be counted
			merge(helper, dearCloth, "{FilterAmount:2147483647}");
			shop.buy(player, IntAttached.with(2, dear));
			helper.assertValueEqual(inventory.countItem(Items.DIAMOND), 5, "diamonds after a price that's too high");
			// As is what's bought
			shop.buy(player, IntAttached.with(429496730, cheap));
			helper.assertValueEqual(inventory.countItem(Items.DIRT), 10, "dirt after buying too much to count");
			helper.assertValueEqual(helper.itemStorageAt(shop.chest).countItem(Items.IRON_INGOT), 30, "iron left");
		});
		helper.runAfterDelay(35, () -> {
			// The list says four, and there's less than nothing left for a fifth
			inventory.clearContent();
			player.setItemInHand(InteractionHand.MAIN_HAND, shop.list(IntAttached.with(1, dear), IntAttached.with(2, cheap)));
			shop.items.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
		});
		helper.runAfterDelay(65, () -> {
			helper.getBlockEntity(dearCloth, TableClothBlockEntity.class).useShop(player);
			ShoppingList list = ShoppingListItem.getList(player.getMainHandItem());
			helper.assertTrue(list != null, "The list is gone");
			helper.assertTrue(list.getPurchases(dear) >= 0, "The list says " + list.getPurchases(dear));
			leave(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = TEN_SECONDS)
	public static void buyersPayForWhatTheyGet(CreateGameTestHelper helper) {
		Shop shop = new Shop(helper);
		shop.items.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
		BlockPos cloth = shop.cloth(new BlockPos(3, 2, 4), Items.GOLD_INGOT, 3);
		ServerPlayer first = joinInSurvival(helper);
		ServerPlayer second = joinInSurvival(helper);
		first.getInventory().setItem(9, new ItemStack(Items.GOLD_INGOT, 3));
		second.getInventory().setItem(9, new ItemStack(Items.GOLD_INGOT, 3));
		StockTickerBlockEntity ticker = helper.getBlockEntity(AllBlockEntityTypes.STOCK_TICKER, shop.ticker);
		helper.runAfterDelay(30, () -> {
			shop.buy(first, IntAttached.with(1, cloth));
			helper.assertValueEqual(first.getInventory().countItem(Items.GOLD_INGOT), 0, "gold the first buyer has left");
			helper.assertTrue(first.getMainHandItem().isEmpty(), "The first buyer still has the list");
			helper.assertValueEqual(ticker.previouslyUsedAddress, "shop", "the address it was sent to");
			shop.buy(second, IntAttached.with(1, cloth));
			helper.assertValueEqual(second.getInventory().countItem(Items.GOLD_INGOT), 3, "gold the second buyer has left");
			helper.assertTrue(second.getMainHandItem().is(AllItems.SHOPPING_LIST), "The second buyer's list is gone");
			helper.assertValueEqual(ticker.receivedPayments.countItem(Items.GOLD_INGOT), 3, "gold in the stock ticker");
		});
		helper.runAfterDelay(60, () -> {
			// It has enough again, but too many packages to send
			shop.items.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
			PackagerBlockEntity packager = helper.getBlockEntity(AllBlockEntityTypes.PACKAGER, shop.chest.above());
			for (int i = 0; i < 60; i++) {
				packager.queuedExitingPackages.add(new BigItemStack(box(Items.DIRT, 1, "")));
			}
		});
		helper.runAfterDelay(90, () -> {
			shop.buy(second, IntAttached.with(1, cloth));
			helper.assertValueEqual(second.getInventory().countItem(Items.GOLD_INGOT), 3, "gold after asking a busy packager");
			helper.assertTrue(second.getMainHandItem().is(AllItems.SHOPPING_LIST), "The list is gone");
			helper.assertValueEqual(shop.items.countItem(Items.IRON_INGOT), 10, "iron left");
			leave(first);
			leave(second);
			helper.succeed();
		});
	}

	@GameTest
	public static void repackagerMakesNothingFromNothing(CreateGameTestHelper helper) {
		ItemStack box = box(Items.APPLE, 5, "");
		PackageOrderWithCrafts order = new PackageOrderWithCrafts(
			new PackageOrder(List.of(new BigItemStack(new ItemStack(Items.APPLE), 5))),
			List.of(new PackageOrderWithCrafts.CraftingEntry(new PackageOrder(List.of()), 1000),
				new PackageOrderWithCrafts.CraftingEntry(new PackageOrder(List.of(new BigItemStack(ItemStack.EMPTY, 1))), 1000))
		);
		PackageItem.setOrder(box, 77, 0, true, 0, true, order);
		PackageRepackageHelper repackager = new PackageRepackageHelper();
		int id = repackager.addPackageFragment(box);
		int boxes = 0;
		int apples = 0;
		for (BigItemStack made : repackager.repack(id, RandomSource.create(1))) {
			boxes += made.count;
			apples += made.count * inBox(made.stack, Items.APPLE);
		}
		helper.assertValueEqual(boxes, 1, "packages");
		helper.assertValueEqual(apples, 5, "apples in them");
		helper.succeed();
	}

	// a stock keeper's categories

	@GameTest
	public static void categoriesAreMadeOfRealFilters(CreateGameTestHelper helper) {
		StockTickerBlockEntity ticker = ticker(helper, named(AllItems.FILTER, "Ores"), named(AllItems.ATTRIBUTE_FILTER, "Food"));
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		BlockPos pos = ticker.getBlockPos();
		refund(player, pos, new ItemStack(AllItems.FILTER, 64));
		helper.assertValueEqual(filters(inventory), 0, "filters without the screen open");
		openCategories(player, ticker);
		refund(player, pos, new ItemStack(AllItems.PACKAGE_FILTER));
		refund(player, pos, new ItemStack(AllItems.FILTER, 64));
		helper.assertValueEqual(filters(inventory), 0, "filters for categories that aren't there");
		ghost(player, new ItemStack(AllItems.PACKAGE_FILTER, 64));
		helper.assertTrue(player.containerMenu.getSlot(0).getItem().isEmpty(), "A made up filter is in the slot");
		player.closeContainer();
		helper.assertValueEqual(filters(inventory), 0, "filters after editing a category that isn't there");
		edit(player, pos, new ItemStack(AllItems.PACKAGE_FILTER, 64), named(AllItems.FILTER, "Ores"), named(AllItems.FILTER, "Ores"));
		helper.assertValueEqual(names(ticker), List.of("Ores", "Food"), "categories after making some up");
		helper.destroyBlock(CENTER);
		helper.assertItemEntityCountIs(AllItems.FILTER, CENTER, 2, 1);
		helper.assertItemEntityCountIs(AllItems.ATTRIBUTE_FILTER, CENTER, 2, 1);
		helper.assertItemEntityNotPresent(AllItems.PACKAGE_FILTER);
		leave(player);
		helper.succeed();
	}

	// What the client sends as its screen is used.
	@GameTest
	public static void categoriesAreEditedByTheScreen(CreateGameTestHelper helper) {
		StockTickerBlockEntity ticker = ticker(helper, named(AllItems.FILTER, "Ores"), named(AllItems.ATTRIBUTE_FILTER, "Food"));
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		BlockPos pos = ticker.getBlockPos();

		// The first gets another name, and they change places
		openCategories(player, ticker);
		ghost(player, named(AllItems.FILTER, "Ores"));
		helper.assertTrue(player.containerMenu.getSlot(0).getItem().is(AllItems.FILTER), "The filter isn't in the slot");
		ghost(player, ItemStack.EMPTY);
		player.closeContainer();
		edit(player, pos, named(AllItems.ATTRIBUTE_FILTER, "Food"), named(AllItems.FILTER, "Gems"));
		helper.assertValueEqual(names(ticker), List.of("Food", "Gems"), "categories after a new name");
		helper.assertValueEqual(filters(inventory), 0, "filters the player has");

		// A new one is added
		openCategories(player, ticker);
		ghost(player, ItemStack.EMPTY);
		player.containerMenu.getSlot(0).set(new ItemStack(AllItems.PACKAGE_FILTER));
		ghost(player, ItemStack.EMPTY);
		player.closeContainer();
		edit(
			player, pos, named(AllItems.ATTRIBUTE_FILTER, "Food"), named(AllItems.FILTER, "Gems"),
			named(AllItems.PACKAGE_FILTER, "Mail")
		);
		helper.assertValueEqual(names(ticker), List.of("Food", "Gems", "Mail"), "categories after adding one");
		helper.assertValueEqual(filters(inventory), 0, "filters the player has");

		// One is thrown out, after it got a new name
		openCategories(player, ticker);
		ghost(player, named(AllItems.FILTER, "Gems"));
		ghost(player, ItemStack.EMPTY);
		refund(player, pos, named(AllItems.FILTER, "Rocks"));
		refund(player, pos, named(AllItems.FILTER, "Rocks"));
		helper.assertValueEqual(inventory.countItem(AllItems.FILTER), 1, "filters given back");
		player.closeContainer();
		edit(player, pos, named(AllItems.ATTRIBUTE_FILTER, "Food"), named(AllItems.PACKAGE_FILTER, "Mail"));
		helper.assertValueEqual(names(ticker), List.of("Food", "Mail"), "categories after throwing one out");

		// One loses its filter while it's edited
		openCategories(player, ticker);
		ghost(player, named(AllItems.PACKAGE_FILTER, "Mail"));
		inventory.setItem(20, player.containerMenu.getSlot(0).remove(1));
		ghost(player, ItemStack.EMPTY);
		player.closeContainer();
		edit(player, pos, named(AllItems.ATTRIBUTE_FILTER, "Food"));
		helper.assertValueEqual(names(ticker), List.of("Food"), "categories after taking a filter out");
		helper.assertValueEqual(filters(inventory), 2, "filters the player has");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public static void categoryScreenLosesNoFilter(CreateGameTestHelper helper) {
		StockTickerBlockEntity ticker = ticker(helper, named(AllItems.FILTER, "Ores"), named(AllItems.ATTRIBUTE_FILTER, "Food"));
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		BlockPos pos = ticker.getBlockPos();
		ItemStack[] both = {named(AllItems.FILTER, "Ores"), named(AllItems.ATTRIBUTE_FILTER, "Food")};

		// Closed with a filter in the slot for a new one
		openCategories(player, ticker);
		ghost(player, ItemStack.EMPTY);
		player.containerMenu.getSlot(0).set(new ItemStack(AllItems.PACKAGE_FILTER));
		player.closeContainer();
		edit(player, pos, both);
		helper.assertValueEqual(inventory.countItem(AllItems.PACKAGE_FILTER), 1, "filters given back");
		helper.assertValueEqual(names(ticker), List.of("Ores", "Food"), "categories after that");

		// Closed while one that's there is edited
		openCategories(player, ticker);
		ghost(player, named(AllItems.FILTER, "Ores"));
		player.closeContainer();
		edit(player, pos, both);
		helper.assertValueEqual(names(ticker), List.of("Ores", "Food"), "categories after closing during an edit");
		helper.assertValueEqual(filters(inventory), 1, "filters the player has");

		// Broken while one that's there is edited
		openCategories(player, ticker);
		ghost(player, named(AllItems.FILTER, "Ores"));
		helper.destroyBlock(CENTER);
		player.closeContainer();
		int lying = (int) helper.getEntitiesBetween(EntityTypes.ITEM, CENTER.offset(-2, -2, -2), CENTER.offset(2, 2, 2)).stream()
			.filter(item -> item.getItem().is(AllItems.FILTER)).count();
		helper.assertValueEqual(lying + inventory.countItem(AllItems.FILTER), 1, "filters after breaking it");
		leave(player);
		helper.succeed();
	}

	// factory gauges

	@GameTest
	public static void gaugesMoveWhereTheyCanBePut(CreateGameTestHelper helper) {
		BlockState gauge = AllBlocks.FACTORY_GAUGE.defaultBlockState()
			.setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR)
			.setValue(FactoryPanelBlock.FACING, Direction.SOUTH);
		for (int x = 0; x < 6; x++) {
			helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
		}
		BlockPos start = new BlockPos(1, 2, 3);
		helper.setBlock(start, gauge);
		helper.getBlockEntity(AllBlockEntityTypes.FACTORY_PANEL, start).addPanel(PanelSlot.BOTTOM_LEFT, UUID.randomUUID());
		ServerPlayer player = joinInSurvival(helper);
		ServerLevel level = helper.getLevel();

		// In the air, on another level, on a packager, and further away than anyone reaches
		BlockPos air = start.above();
		BlockPos step = new BlockPos(2, 3, 5);
		helper.setBlock(step.below(), Blocks.STONE);
		BlockPos packager = new BlockPos(3, 2, 3);
		helper.setBlock(packager.below(), AllBlocks.PACKAGER.defaultBlockState().setValue(PackagerBlock.FACING, Direction.UP));
		BlockPos far = start.offset(0, 0, 20);
		level.setBlockAndUpdate(helper.absolutePos(far.below()), Blocks.STONE.defaultBlockState());
		for (BlockPos target : new BlockPos[]{air, step, packager, far}) {
			move(helper, player, start, target);
			boolean moved = level.getBlockState(helper.absolutePos(target)).is(AllBlocks.FACTORY_GAUGE);
			level.setBlockAndUpdate(helper.absolutePos(far.below()), target == far ? Blocks.AIR.defaultBlockState() :
				Blocks.STONE.defaultBlockState());
			helper.assertFalse(moved, "The gauge moved to " + target);
			helper.assertTrue(isActive(helper, start), "The gauge left for " + target);
		}

		// To where it fits, but not while something it's linked to is too far from there
		BlockPos end = new BlockPos(4, 2, 3);
		ServerFactoryPanelBehaviour behaviour = panel(helper, start);
		FactoryPanelPosition linked = new FactoryPanelPosition(helper.absolutePos(new BlockPos(-22, 2, 3)), PanelSlot.TOP_LEFT);
		behaviour.targeting.add(linked);
		move(helper, player, start, end);
		helper.assertBlockPresent(Blocks.AIR, end);
		behaviour.targeting.remove(linked);
		move(helper, player, start, end);
		helper.assertBlockPresent(AllBlocks.FACTORY_GAUGE, end);
		helper.assertTrue(isActive(helper, end), "The gauge didn't move to where it fits");
		leave(player);
		helper.succeed();
	}

	private static void move(CreateGameTestHelper helper, ServerPlayer player, BlockPos from, BlockPos to) {
		AllHandle.onFactoryPanelConnection(player.connection, new FactoryPanelConnectionPacket(
			new FactoryPanelPosition(helper.absolutePos(to), PanelSlot.BOTTOM_LEFT),
			new FactoryPanelPosition(helper.absolutePos(from), PanelSlot.BOTTOM_LEFT),
			true
		));
	}

	private static ServerFactoryPanelBehaviour panel(CreateGameTestHelper helper, BlockPos pos) {
		return ServerFactoryPanelBehaviour.at(
			helper.getLevel(),
			new FactoryPanelPosition(helper.absolutePos(pos), PanelSlot.BOTTOM_LEFT)
		);
	}

	private static boolean isActive(CreateGameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FactoryPanelBlockEntity be
			&& be.panels.get(PanelSlot.BOTTOM_LEFT).isActive();
	}

	// contraptions

	@GameTest
	public static void movingDeployerKeepsWhatItHolds(CreateGameTestHelper helper) {
		ServerPlayer player = joinInSurvival(helper);
		Inventory inventory = player.getInventory();
		helper.setBlock(CENTER.above(2), AllBlocks.DEPLOYER.defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP));
		AbstractContraptionEntity contraption = assemble(helper, CENTER).getMovedContraption();
		inventory.setItem(0, new ItemStack(Items.EMERALD, 3));
		swap(player, contraption);
		helper.assertValueEqual(inventory.countItem(Items.EMERALD), 0, "emeralds after giving them");
		contraption = reload(helper, contraption);
		swap(player, contraption);
		helper.assertValueEqual(inventory.countItem(Items.EMERALD), 3, "emeralds taken out after loading it");
		contraption = reload(helper, reload(helper, contraption));
		inventory.clearContent();
		swap(player, contraption);
		helper.assertValueEqual(inventory.countItem(Items.EMERALD), 0, "emeralds in a hand that was emptied before");
		contraption.discard();
		leave(player);
		helper.succeed();
	}

	private static void swap(ServerPlayer player, AbstractContraptionEntity contraption) {
		contraption.handlePlayerInteraction(player, BlockPos.ZERO.above(), Direction.UP, InteractionHand.MAIN_HAND);
	}

	/** Saves an entity and loads it again, as happens with its chunk. */
	private static AbstractContraptionEntity reload(CreateGameTestHelper helper, AbstractContraptionEntity entity) {
		ServerLevel level = helper.getLevel();
		try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(entity.problemPath(), Create.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(problems, level.registryAccess());
			entity.save(output);
			entity.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
			return (AbstractContraptionEntity) EntityType.create(
				TagValueInput.create(problems, level.registryAccess(), output.buildResult()),
				level,
				new EntitySpawnRequest(EntitySpawnReason.LOAD, false)
			).orElseThrow();
		}
	}

	@GameTest
	public static void blocksThatCannotBePlacedDropWhatTheyHold(CreateGameTestHelper helper) {
		BlockPos pos = CENTER.above(2);
		for (Block block : List.of(
			Blocks.CHEST, Blocks.BARREL, Blocks.DISPENSER, Blocks.SHULKER_BOX, AllBlocks.TOOLBOX.brown(), AllBlocks.ITEM_VAULT, AllBlocks.DEPOT,
			AllBlocks.DEPLOYER, AllBlocks.MILLSTONE, AllBlocks.SMART_CHUTE
		)) {
			String name = block.getName().getString();
			helper.setBlock(pos, block);
			BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
			ItemStack apples = new ItemStack(Items.APPLE, 3);
			if (block == AllBlocks.DEPLOYER) {
				merge(helper, pos, "{Inventory:{Inventory:[{Slot:0b,id:\"minecraft:apple\",count:3}]}}");
			} else if (block == AllBlocks.SMART_CHUTE) {
				merge(helper, pos, "{Item:{id:\"minecraft:apple\",count:3}}");
			} else if (block == AllBlocks.DEPOT) {
				helper.getBehavior(pos, DepotBehaviour.TYPE).setHeldItem(new TransportedItemStack(apples));
			} else if (entity instanceof ItemVaultBlockEntity vault) {
				vault.getInventoryOfBlock().setItem(0, apples);
			} else {
				helper.itemStorageAt(pos).setItem(0, apples);
			}
			MechanicalBearingBlockEntity bearing = assemble(helper, CENTER);
			helper.assertBlockPresent(Blocks.AIR, pos);

			helper.setBlock(pos, Blocks.COMMAND_BLOCK);
			BlockEntity inTheWay = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
			bearing.disassemble();
			helper.assertBlockPresent(Blocks.COMMAND_BLOCK, pos);
			helper.assertTrue(
				helper.getLevel().getBlockEntity(helper.absolutePos(pos)) == inTheWay,
				"The command block lost its data to: " + name
			);
			helper.assertValueEqual(takeDrops(helper, Items.APPLE), 3, "apples dropped from: " + name);
			helper.setBlock(pos, Blocks.AIR);
			helper.setBlock(CENTER.above(), Blocks.AIR);
			helper.setBlock(CENTER, Blocks.AIR);
		}
		helper.succeed();
	}

	/** Takes away what lies around, and says how many of an item that were. */
	private static int takeDrops(CreateGameTestHelper helper, Item item) {
		int count = 0;
		for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(4))) {
			count += countIn(entity.getItem(), item);
			entity.discard();
		}
		return count;
	}

	// How many there are in a stack, or in what the block it's of holds.
	private static int countIn(ItemStack stack, Item item) {
		if (stack.is(item)) {
			return stack.getCount();
		}
		int count = 0;
		for (ItemStack stored : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList()) {
			count += countIn(stored, item);
		}
		ToolboxInventory toolbox = stack.get(AllDataComponents.TOOLBOX_INVENTORY);
		return toolbox == null ? count : count + toolbox.countItem(item);
	}

	@GameTest
	public static void vaultsKeepTheRestWithoutOnePart(CreateGameTestHelper helper) {
		BlockState vault = AllBlocks.ITEM_VAULT.defaultBlockState().setValue(ItemVaultBlock.HORIZONTAL_AXIS, Direction.Axis.X);
		BlockPos first = new BlockPos(1, 2, 1);
		BlockPos second = new BlockPos(1, 2, 5);
		for (BlockPos bearing : List.of(first, second)) {
			for (int x = 0; x < 2; x++) {
				helper.setBlock(bearing.offset(x, 2, 0), vault);
			}
		}
		helper.runAfterDelay(5, () -> {
			for (BlockPos bearing : List.of(first, second)) {
				BlockPos pos = bearing.above(2);
				helper.getBlockEntity(AllBlockEntityTypes.ITEM_VAULT, pos).getInventoryOfBlock().setItem(0, new ItemStack(Items.APPLE, 3));
				helper.getBlockEntity(AllBlockEntityTypes.ITEM_VAULT, pos.east()).getInventoryOfBlock().setItem(0, new ItemStack(Items.APPLE, 3));
				MechanicalBearingBlockEntity assembled = assemble(helper, bearing);
				helper.assertBlockPresent(Blocks.AIR, pos.east());
				helper.setBlock(bearing == first ? pos : pos.east(), Blocks.BEDROCK);
				assembled.disassemble();
			}
			helper.assertValueEqual(takeDrops(helper, Items.APPLE), 6, "apples from the parts that weren't placed");
		});
		helper.runAfterDelay(10, () -> {
			helper.assertValueEqual(helper.itemStorageAt(first.offset(1, 2, 0)).countItem(Items.APPLE), 3, "apples in the vault without its first block");
			helper.assertValueEqual(helper.itemStorageAt(second.above(2)).countItem(Items.APPLE), 3, "apples in the vault without its last block");
			helper.succeed();
		});
	}

	@GameTest
	public static void savedStorageIsOnlySoBig(CreateGameTestHelper helper) {
		for (String type : List.of("simple", "chest", "dispenser", "vault", "fallback")) {
			MountedItemStorage storage = MountedItemStorage.CODEC.parse(
				helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE),
				parse("{type:\"create:" + type + "\",value:{size:1000000,items:{\"0\":{id:\"minecraft:apple\",count:3}}}}")
			).getOrThrow();
			helper.assertValueEqual(storage.getContainerSize(), 2048, "slots of: " + type);
			helper.assertValueEqual(storage.countItem(Items.APPLE), 3, "apples in: " + type);
		}
		helper.succeed();
	}

	// trains

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = THIRTY_SECONDS, skyAccess = true)
	public static void trainTakesMailOnce(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos box = new BlockPos(6, 1, 5);
		postbox(helper, box, new BlockPos(-2, 0, 0), "shed", box(Items.FLINT, 3, "elsewhere"));
		PostboxBlockEntity postbox = helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, box);
		Train[] train = new Train[1];
		helper.startSequence()
			.thenExecuteAfter(20, () -> {
				helper.assertTrue(line.placeTrain(), "Can't assemble at the station");
				BlockPos chest = new BlockPos(2, 2, 3);
				helper.setBlock(chest, Blocks.CHEST);
				// As when a player sets its address: the station knows what is in it
				postbox.setChanged();
				helper.assertValueEqual(inBoxes(port(helper, line, box).offlineBuffer, Items.FLINT), 3, "flint the station knows of");
			})
			.thenExecuteAfter(5, () -> {
				train[0] = line.assemble();
				helper.assertTrue(train[0] != null, "No train was assembled");
			})
			.thenWaitUntil(() -> helper.assertValueEqual(
				inBoxes(train[0].carriages.getFirst().storage.getAllItems(), Items.FLINT),
				3,
				"flint on the train"
			))
			.thenExecute(() -> {
				Container cargo = train[0].carriages.getFirst().storage.getAllItems();
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.FLINT), 0, "flint in the postbox");
				// This is what trains find once the postbox isn't loaded
				GlobalPackagePort port = port(helper, line, box);
				helper.assertValueEqual(inBoxes(port.offlineBuffer, Items.FLINT), 0, "flint the station still has");

				cargo.setItem(9, box(Items.APPLE, 2, "shed"));
				line.start.getStation().runMailTransfer();
				helper.assertValueEqual(inBoxes(cargo, Items.APPLE), 0, "apples on the train");
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.APPLE), 2, "apples in the postbox");
				helper.assertValueEqual(inBoxes(port.offlineBuffer, Items.APPLE), 2, "apples the station has");

				// A train was there while the postbox wasn't loaded. Now it is, but it hasn't ticked.
				port.offlineBuffer.setItem(0, box(Items.DIRT, 4, "elsewhere"));
				port.offlineBuffer.setItem(1, box(Items.APPLE, 2, "shed"));
				port.primed = true;
				line.start.getStation().runMailTransfer();
				helper.assertValueEqual(inBoxes(cargo, Items.DIRT), 4, "dirt on the train");
				line.start.attachPackagePort(postbox);
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.DIRT), 0, "dirt in the postbox");
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.APPLE), 2, "apples in the postbox after that");
			})
			.thenSucceed();
	}

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void stationKnowsWhatPostboxesHold(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos box = new BlockPos(6, 1, 5);
		postbox(helper, box, new BlockPos(-2, 0, 0), "shed", box(Items.STICK, 3, "shed"));
		PostboxBlockEntity postbox = helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, box);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(port(helper, line, box) != null, "The station doesn't know the postbox"))
			.thenExecute(() -> {
				// A train brings a package while the postbox isn't loaded
				GlobalPackagePort port = port(helper, line, box);
				helper.assertValueEqual(inBoxes(port.offlineBuffer, Items.STICK), 3, "sticks the station knows of");
				port.offlineBuffer.insert(box(Items.APPLE, 2, "shed"));
				port.primed = true;
				helper.getLevel().getChunkAt(postbox.getBlockPos()).tryMarkSaved();
				line.start.attachPackagePort(postbox);
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.STICK), 3, "sticks in the postbox");
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.APPLE), 2, "apples in the postbox");
				helper.assertTrue(
					helper.getLevel().getChunkAt(postbox.getBlockPos()).isUnsaved(),
					"The packages that were brought won't be saved"
				);
			})
			.thenSucceed();
	}

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void postboxTakesItsMailAlong(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos bearing = new BlockPos(8, 1, 5);
		BlockPos box = bearing.above(2);
		postbox(helper, box, new BlockPos(-4, -2, 0), "shed", box(Items.FLINT, 3, "elsewhere"));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(port(helper, line, box) != null, "The station doesn't know the postbox"))
			.thenExecute(() -> {
				assemble(helper, bearing);
				helper.assertBlockPresent(Blocks.AIR, box);
				helper.assertTrue(port(helper, line, box) == null, "The station still has what left with the contraption");
			})
			.thenSucceed();
	}

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void postboxHasItsMailOnceItLoads(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos box = new BlockPos(6, 2, 5);
		BlockPos below = box.below();
		postbox(helper, box, new BlockPos(-2, -1, 0), "shed", box(Items.STICK, 3, "shed"));
		// With a signal it does nothing by itself
		helper.setBlock(below.north(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(below, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.ENABLED, false));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(port(helper, line, box) != null, "The station doesn't know the postbox"))
			.thenExecute(() -> {
				PostboxBlockEntity postbox = loadedAfterMail(helper, line, box);
				HopperBlockEntity hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(below));
				HopperBlockEntity.suckInItems(helper.getLevel(), hopper);
				helper.assertValueEqual(inBoxes(hopper, Items.STICK), 3, "sticks in the hopper");
				ItemStack left = HopperBlockEntity.addItem(null, postbox.inventory, box(Items.FLINT, 4, "elsewhere"), Direction.DOWN);
				helper.assertTrue(left.isEmpty(), "The hopper can't put its package in");
			})
			.thenExecuteAfter(25, () -> {
				Container mail = helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, box).inventory;
				Container known = port(helper, line, box).offlineBuffer;
				for (Container container : List.of(mail, known)) {
					String place = container == mail ? " in the postbox" : " the station knows of";
					helper.assertValueEqual(inBoxes(container, Items.STICK), 0, "sticks" + place);
					helper.assertValueEqual(inBoxes(container, Items.APPLE), 2, "apples" + place);
					helper.assertValueEqual(inBoxes(container, Items.FLINT), 4, "flint" + place);
				}
			})
			.thenSucceed();
	}

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void postboxDropsItsMailOnceItLoads(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos box = new BlockPos(6, 1, 5);
		postbox(helper, box, new BlockPos(-2, 0, 0), "shed", box(Items.STICK, 3, "shed"));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(port(helper, line, box) != null, "The station doesn't know the postbox"))
			.thenExecute(() -> {
				GlobalStation station = line.start.getStation();
				loadedAfterMail(helper, line, box);
				// The station's block is there, but it doesn't know its place on the track yet
				unload(helper, line.start);
				helper.destroyBlock(box);
				helper.assertValueEqual(lyingAround(helper, Items.STICK), 3, "sticks from the postbox");
				helper.assertValueEqual(lyingAround(helper, Items.APPLE), 2, "apples from the postbox");
				helper.assertTrue(station.connectedPorts.isEmpty(), "The station still has what was dropped");
			})
			.thenSucceed();
	}

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void postboxWithoutItsStationStaysOpen(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos box = new BlockPos(6, 1, 5);
		postbox(helper, box, new BlockPos(-2, 0, 0), "shed", box(Items.STICK, 3, "shed"));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(port(helper, line, box) != null, "The station doesn't know the postbox"))
			.thenExecute(() -> {
				helper.getLevel().destroyBlock(line.start.getBlockPos(), false);
				PostboxBlockEntity postbox = loaded(helper, unload(helper, helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, box)));
				helper.assertValueEqual(inBoxes(postbox.inventory, Items.STICK), 3, "sticks in the postbox");
				ItemStack left = HopperBlockEntity.addItem(null, postbox.inventory, box(Items.FLINT, 4, "elsewhere"), Direction.DOWN);
				helper.assertTrue(left.isEmpty(), "The hopper can't put its package in");
			})
			.thenExecuteAfter(25, () -> {
				Container mail = helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, box).inventory;
				helper.assertValueEqual(inBoxes(mail, Items.FLINT), 4, "flint in the postbox");
			})
			.thenSucceed();
	}

	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = THIRTY_SECONDS, skyAccess = true)
	public static void ridersOfRidersComeBackWithTheTrain(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		BlockPos seat = new BlockPos(2, 2, 3);
		Mob[] mobs = new Mob[2];
		Train[] train = new Train[1];
		Runnable bothRide = () -> {
			List<Mob> pigs = new ArrayList<>(helper.getEntitiesBetween(EntityTypes.PIG, new BlockPos(-2, 0, 0), new BlockPos(12, 8, 6)));
			List<Mob> zombies = new ArrayList<>(helper.getEntitiesBetween(EntityTypes.HUSK, new BlockPos(-2, 0, 0), new BlockPos(12, 8, 6)));
			helper.assertValueEqual(pigs.size(), 1, "pigs");
			helper.assertValueEqual(zombies.size(), 1, "husks");
			helper.assertTrue(zombies.getFirst().getVehicle() == pigs.getFirst(), "The husk doesn't ride the pig");
			helper.assertTrue(pigs.getFirst().getVehicle() == train[0].carriages.getFirst().anyAvailableEntity(), "The pig isn't on the train");
		};
		helper.startSequence()
			.thenExecuteAfter(20, () -> {
				helper.assertTrue(line.placeTrain(), "Can't assemble at the station");
				helper.setBlock(seat, AllBlocks.SEAT.red());
				mobs[0] = helper.spawnWithNoFreeWill(EntityTypes.PIG, seat);
				mobs[1] = helper.spawnWithNoFreeWill(EntityTypes.HUSK, seat);
				SeatBlock.sitDown(helper.getLevel(), helper.absolutePos(seat), mobs[0]);
				helper.assertTrue(mobs[1].startRiding(mobs[0], true, true), "The husk can't ride the pig");
			})
			.thenExecuteAfter(5, () -> {
				train[0] = line.assemble();
				helper.assertTrue(train[0] != null, "No train was assembled");
			})
			.thenExecuteAfter(10, bothRide)
			// As when nobody is near it
			.thenExecute(() -> train[0].carriages.getFirst().anyAvailableEntity().leftTickingChunks = true)
			.thenExecuteAfter(10, bothRide)
			.thenSucceed();
	}

	// helpers

	/** A stock ticker with a keeper and a chest of goods on its own network. */
	private static class Shop {
		final BlockPos chest = new BlockPos(1, 2, 1);
		final BlockPos ticker = new BlockPos(5, 2, 1);
		final Container items;
		private final CreateGameTestHelper helper;
		private final UUID network = UUID.randomUUID();
		private final UUID owner = UUID.randomUUID();

		Shop(CreateGameTestHelper helper) {
			this.helper = helper;
			String frequency = "{Freq:[I;" + ints(network) + "]}";
			helper.setBlock(chest, Blocks.CHEST);
			items = helper.itemStorageAt(chest);
			helper.setBlock(chest.above(), AllBlocks.PACKAGER.defaultBlockState().setValue(PackagerBlock.FACING, Direction.UP));
			helper.setBlock(chest.above(2), AllBlocks.STOCK_LINK.defaultBlockState()
				.setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR).setValue(FactoryPanelBlock.FACING, Direction.SOUTH));
			merge(helper, chest.above(2), frequency);
			helper.setBlock(ticker, AllBlocks.STOCK_TICKER);
			merge(helper, ticker, frequency);
			helper.setBlock(ticker.east(), AllBlocks.BLAZE_BURNER.defaultBlockState()
				.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
		}

		/** @return where a table cloth is that sells ten iron ingots for this */
		BlockPos cloth(BlockPos pos, Item price, int amount) {
			helper.setBlock(pos, AllBlocks.TABLE_CLOTH.red().defaultBlockState().setValue(TableClothBlock.HAS_BE, true));
			BlockPos offset = ticker.subtract(pos);
			merge(helper, pos, "{Facing:\"north\",Filter:{id:\"" + price + "\",count:1},FilterAmount:" + amount
				+ ",UpTo:1b,OwnerUUID:[I;" + ints(owner) + "],RequestData:{encoded_request:{ordered_stacks:{entries:[{item_stack:{"
				+ "id:\"minecraft:iron_ingot\",count:1},count:10}]},ordered_crafts:[]},encoded_target_address:\"shop\","
				+ "target_offset:[I;" + offset.getX() + "," + offset.getY() + "," + offset.getZ()
				+ "],target_dim:\"minecraft:overworld\",is_valid:1b}}");
			return helper.absolutePos(pos);
		}

		@SafeVarargs
		final ItemStack list(IntAttached<BlockPos>... purchases) {
			ShoppingList list = new ShoppingList(new ArrayList<>(Arrays.asList(purchases)), owner, network);
			return ShoppingListItem.saveList(new ItemStack(AllItems.SHOPPING_LIST), list, "shop");
		}

		@SafeVarargs
		final void buy(ServerPlayer player, IntAttached<BlockPos>... purchases) {
			player.setItemInHand(InteractionHand.MAIN_HAND, list(purchases));
			StockTickerInteractionHandler.interactWithLogisticsManagerAt(player, helper.getLevel(), helper.absolutePos(ticker));
		}

		private static String ints(UUID id) {
			return String.join(",", Arrays.stream(UUIDUtil.uuidToIntArray(id)).mapToObj(String::valueOf).toList());
		}
	}

	private static StockTickerBlockEntity ticker(CreateGameTestHelper helper, ItemStack... categories) {
		helper.setBlock(CENTER, AllBlocks.STOCK_TICKER);
		StockTickerBlockEntity ticker = helper.getBlockEntity(AllBlockEntityTypes.STOCK_TICKER, CENTER);
		ticker.categories.addAll(List.of(categories));
		return ticker;
	}

	private static ItemStack named(Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		return stack;
	}

	private static List<String> names(StockTickerBlockEntity ticker) {
		return ticker.categories.stream().map(stack -> stack.getHoverName().getString()).toList();
	}

	private static int filters(Inventory inventory) {
		return inventory.countItem(AllItems.FILTER) + inventory.countItem(AllItems.ATTRIBUTE_FILTER)
			+ inventory.countItem(AllItems.PACKAGE_FILTER);
	}

	private static void openCategories(ServerPlayer player, StockTickerBlockEntity ticker) {
		MenuProvider.openHandledScreen(player, ticker::createCategoryMenu);
		if (!(player.containerMenu instanceof StockKeeperCategoryMenu)) {
			throw new IllegalStateException("The categories didn't open");
		}
	}

	private static void ghost(ServerPlayer player, ItemStack stack) {
		AllHandle.onGhostItemSubmit(player.connection, new GhostItemSubmitPacket(stack, 0));
	}

	private static void refund(ServerPlayer player, BlockPos pos, ItemStack stack) {
		AllHandle.onStockKeeperCategoryRefund(player.connection, new StockKeeperCategoryRefundPacket(pos, stack));
	}

	private static void edit(ServerPlayer player, BlockPos pos, ItemStack... categories) {
		AllHandle.onStockKeeperCategoryEdit(player.connection, new StockKeeperCategoryEditPacket(pos, new ArrayList<>(List.of(categories))));
	}

	private static ChainConveyorBlockEntity conveyor(CreateGameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, AllBlocks.CHAIN_CONVEYOR);
		return helper.getBlockEntity(AllBlockEntityTypes.CHAIN_CONVEYOR, pos);
	}

	/** Has a bearing take what's two blocks above it, with a slime block in between. */
	private static MechanicalBearingBlockEntity assemble(CreateGameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.above(), Blocks.SLIME_BLOCK);
		helper.setBlock(pos, AllBlocks.MECHANICAL_BEARING.defaultBlockState()
			.setValue(MechanicalBearingBlock.FACING, Direction.UP));
		MechanicalBearingBlockEntity bearing = helper.getBlockEntity(AllBlockEntityTypes.MECHANICAL_BEARING, pos);
		bearing.assemble();
		helper.assertTrue(bearing.getMovedContraption() != null, "Nothing was assembled");
		return bearing;
	}

	/** The postbox as it is when its chunk loads, before it ticks. A train left apples while it wasn't loaded. */
	private static PostboxBlockEntity loadedAfterMail(CreateGameTestHelper helper, TrainLine line, BlockPos pos) {
		BlockEntity saved = unload(helper, helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, pos));
		GlobalPackagePort port = port(helper, line, pos);
		port.offlineBuffer.insert(box(Items.APPLE, 2, "shed"));
		port.mailMoved(null);
		return loaded(helper, saved);
	}

	/** Takes it out of the world as its chunk does. Gives what is loaded from what was saved. */
	private static BlockEntity unload(CreateGameTestHelper helper, SmartBlockEntity be) {
		ServerLevel level = helper.getLevel();
		CompoundTag saved = be.saveWithFullMetadata(level.registryAccess());
		be.onChunkUnloaded();
		level.removeBlockEntity(be.getBlockPos());
		return BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(), saved, level.registryAccess());
	}

	private static PostboxBlockEntity loaded(CreateGameTestHelper helper, BlockEntity saved) {
		helper.getLevel().setBlockEntity(saved);
		return (PostboxBlockEntity) saved;
	}

	private static void postbox(CreateGameTestHelper helper, BlockPos pos, BlockPos station, String address, ItemStack mail) {
		helper.setBlock(pos, AllBlocks.POSTBOX.white());
		merge(helper, pos, "{AddressFilter:\"" + address + "\",AcceptsPackages:1b,Target:{type:\"create:train_station\","
			+ "relative_pos:[I;" + station.getX() + "," + station.getY() + "," + station.getZ() + "]}}");
		helper.getBlockEntity(AllBlockEntityTypes.PACKAGE_POSTBOX, pos).inventory.setItem(0, mail);
	}

	private static GlobalPackagePort port(CreateGameTestHelper helper, TrainLine line, BlockPos pos) {
		return line.start.getStation() == null ? null : line.start.getStation().connectedPorts.get(helper.absolutePos(pos));
	}

	private static ItemStack box(Item item, int count, String address) {
		ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
		contents.setItem(0, new ItemStack(item, count));
		ItemStack box = PackageItem.containing(contents);
		if (!address.isEmpty()) {
			PackageItem.addAddress(box, address);
		}
		return box;
	}

	private static int inBox(ItemStack box, Item item) {
		return PackageItem.isPackage(box) ? PackageItem.getContents(box).countItem(item) * box.getCount() : 0;
	}

	private static int inBoxes(Container container, Item item) {
		int count = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			count += inBox(container.getItem(slot), item);
		}
		return count;
	}

	/** How many of an item are in packages the player has. */
	private static int held(ServerPlayer player, Item item) {
		return inBoxes(player.getInventory(), item);
	}

	/** How many of an item are in packages that lie around. */
	private static int lyingAround(CreateGameTestHelper helper, Item item) {
		AABB area = new AABB(helper.absolutePos(CENTER)).inflate(4);
		int count = 0;
		for (PackageEntity entity : helper.getLevel().getEntitiesOfClass(PackageEntity.class, area)) {
			count += inBox(entity.box, item);
		}
		for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, area)) {
			count += inBox(entity.getItem(), item);
		}
		return count;
	}

	private static boolean paste(CreateGameTestHelper helper, ServerFilteringBehaviour filtering, String clipboard, ServerPlayer player, Direction side) {
		return filtering.readFromClipboard(input(helper, parse(clipboard)), player, side, false);
	}

	/** What `/data merge block` does. */
	private static void merge(CreateGameTestHelper helper, BlockPos pos, String data) {
		BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		CompoundTag tag = be.saveWithoutMetadata(helper.getLevel().registryAccess());
		tag.merge(parse(data));
		be.loadWithComponents(input(helper, tag));
		be.setChanged();
	}

	private static ValueInput input(CreateGameTestHelper helper, CompoundTag tag) {
		return TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag);
	}

	private static CompoundTag parse(String data) {
		try {
			return TagParser.parseCompoundFully(data);
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException(data, e);
		}
	}
}
