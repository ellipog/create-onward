package com.zurrtum.create.client.gametest;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.catnip.gui.ScreenOpener;
import com.zurrtum.create.client.content.contraptions.elevator.ElevatorContactScreen;
import com.zurrtum.create.client.content.equipment.blueprint.BlueprintScreen;
import com.zurrtum.create.client.content.equipment.clipboard.ClipboardScreen;
import com.zurrtum.create.client.content.equipment.goggles.GoggleConfigScreen;
import com.zurrtum.create.client.content.equipment.symmetryWand.SymmetryWandScreen;
import com.zurrtum.create.client.content.equipment.toolbox.ToolboxScreen;
import com.zurrtum.create.client.content.equipment.zapper.terrainzapper.WorldshaperScreen;
import com.zurrtum.create.client.content.kinetics.transmission.sequencer.SequencedGearshiftScreen;
import com.zurrtum.create.client.content.logistics.factoryBoard.FactoryPanelScreen;
import com.zurrtum.create.client.content.logistics.factoryBoard.FactoryPanelSetItemScreen;
import com.zurrtum.create.client.content.logistics.filter.AttributeFilterScreen;
import com.zurrtum.create.client.content.logistics.filter.FilterScreen;
import com.zurrtum.create.client.content.logistics.filter.PackageFilterScreen;
import com.zurrtum.create.client.content.logistics.packagePort.PackagePortScreen;
import com.zurrtum.create.client.content.logistics.redstoneRequester.RedstoneRequesterScreen;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperCategoryScreen;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import com.zurrtum.create.client.content.redstone.displayLink.DisplayLinkScreen;
import com.zurrtum.create.client.content.redstone.link.controller.LinkedControllerScreen;
import com.zurrtum.create.client.content.redstone.thresholdSwitch.ThresholdSwitchScreen;
import com.zurrtum.create.client.content.schematics.cannon.SchematicannonScreen;
import com.zurrtum.create.client.content.schematics.table.SchematicTableScreen;
import com.zurrtum.create.client.content.trains.schedule.ScheduleScreen;
import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsScreen;
import com.zurrtum.create.client.ponder.foundation.ui.PonderTagIndexScreen;
import com.zurrtum.create.content.equipment.blueprint.BlueprintEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.factoryBoard.PanelSlot;
import com.zurrtum.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.zurrtum.create.content.logistics.factoryBoard.ServerFactoryPanelBehaviour;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.zurrtum.create.foundation.gui.menu.MenuProvider;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.UUID;

/**
 * Opens every screen the way a player does where that takes one click.
 */
public class TestScreens extends ClientTest {
	private static final BlockPos TARGET = new BlockPos(0, FLOOR + 1, 2);

	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		this.context = context;
		this.world = world;
		world.getServer().runCommand("gamemode creative @a");
		moveTo(world, 0.5, FLOOR, 0.5, 0, 0);

		block(AllBlocks.TOOLBOX.pick(DyeColor.BROWN).defaultBlockState(), ToolboxScreen.class);
		block(AllBlocks.SCHEMATIC_TABLE.defaultBlockState(), SchematicTableScreen.class);
		block(AllBlocks.SCHEMATICANNON.defaultBlockState(), SchematicannonScreen.class);
		onServer((level, player) -> level.setBlockAndUpdate(TARGET.east(), AllBlocks.BLAZE_BURNER.defaultBlockState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING)));
		block(AllBlocks.STOCK_TICKER.defaultBlockState(), StockKeeperCategoryScreen.class);
		open("stock-keeper-request", StockKeeperRequestScreen.class, () -> onServer((level, player) -> {
			StockTickerBlockEntity ticker = (StockTickerBlockEntity) level.getBlockEntity(TARGET);
			MenuProvider.openHandledScreen(player, ticker::createRequestMenu);
			ticker.getRecentSummary().divideAndSendTo(player, TARGET);
		}));
		block(AllBlocks.REDSTONE_REQUESTER.defaultBlockState(), RedstoneRequesterScreen.class);
		block(AllBlocks.POSTBOX.pick(DyeColor.WHITE).defaultBlockState(), PackagePortScreen.class);
		block(AllBlocks.PACKAGE_FROGPORT.defaultBlockState(), PackagePortScreen.class);
		block(AllBlocks.SEQUENCED_GEARSHIFT.defaultBlockState(), SequencedGearshiftScreen.class);
		block(AllBlocks.THRESHOLD_SWITCH.defaultBlockState(), ThresholdSwitchScreen.class);
		block(AllBlocks.ELEVATOR_CONTACT.defaultBlockState(), ElevatorContactScreen.class);

		place(AllBlocks.DISPLAY_LINK.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
		onServer((level, player) -> {
			level.setBlockAndUpdate(TARGET.below(), AllBlocks.CUCKOO_CLOCK.defaultBlockState());
			level.setBlockAndUpdate(TARGET.east(), Blocks.LECTERN.defaultBlockState());
			DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) level.getBlockEntity(TARGET);
			link.target(TARGET.east());
			link.notifyUpdate();
		});
		context.waitTicks(5);
		open("display-link", DisplayLinkScreen.class, this::use);

		place(AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
		openValueSettings();

		onServer((level, player) -> {
			level.setBlock(TARGET.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlockAndUpdate(TARGET, AllBlocks.FACTORY_GAUGE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
			gauge(level).addPanel(PanelSlot.BOTTOM_LEFT, UUID.randomUUID());
		});
		context.waitTicks(5);
		open("factory-gauge-set-item", FactoryPanelSetItemScreen.class, () -> onServer((level, player) -> panel(level).openHandledScreen(player)));
		onServer((level, player) -> panel(level).setFilter(new ItemStack(Items.COMPASS)));
		context.waitTicks(5);
		open("factory-gauge", FactoryPanelScreen.class, () -> context.runOnClient(client -> ScreenOpener.open(new FactoryPanelScreen(
			((FactoryPanelBlockEntity) client.level.getBlockEntity(TARGET)).panels.get(PanelSlot.BOTTOM_LEFT)))));

		place(Blocks.AIR.defaultBlockState());
		moveTo(world, 0.5, FLOOR, 0.5, 0, -60);
		item(new ItemStack(AllItems.FILTER), FilterScreen.class);
		item(new ItemStack(AllItems.ATTRIBUTE_FILTER), AttributeFilterScreen.class);
		item(new ItemStack(AllItems.PACKAGE_FILTER), PackageFilterScreen.class);
		item(new ItemStack(AllItems.SCHEDULE), ScheduleScreen.class);
		item(new ItemStack(AllItems.CLIPBOARD), ClipboardScreen.class);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(3);
		item(new ItemStack(AllItems.LINKED_CONTROLLER), LinkedControllerScreen.class);
		item(new ItemStack(AllItems.WAND_OF_SYMMETRY), SymmetryWandScreen.class);
		item(new ItemStack(AllItems.WORLDSHAPER), WorldshaperScreen.class);
		context.getInput().releaseKey(options -> options.keyShift);

		onServer((level, player) -> {
			player.getInventory().clearContent();
			for (int x = -1; x <= 1; x++) {
				for (int y = 0; y <= 2; y++) {
					level.setBlockAndUpdate(new BlockPos(x, FLOOR + y, 3), Blocks.STONE.defaultBlockState());
				}
			}
			BlueprintEntity blueprint = new BlueprintEntity(level, TARGET, Direction.NORTH, Direction.DOWN);
			level.addFreshEntity(blueprint);
		});
		moveTo(world, 0.5, FLOOR, 0.5, 0, 0);
		context.waitTicks(5);
		open("blueprint", BlueprintScreen.class, () -> context.getInput().pressKey(options -> options.keyUse));

		open("goggle-config", GoggleConfigScreen.class, () -> context.runOnClient(client -> ScreenOpener.open(new GoggleConfigScreen())));
		open("ponder-index", PonderTagIndexScreen.class, () -> context.runOnClient(client -> ScreenOpener.open(new PonderTagIndexScreen())));
	}

	/** Holding the button opens the board, letting go over another value sets it. */
	private void openValueSettings() {
		try {
			context.getInput().lookAt(TARGET);
			context.waitTick();
			context.getInput().holdKey(options -> options.keyUse);
			context.waitForScreen(ValueSettingsScreen.class);
			context.waitTicks(10);
			context.takeScreenshot("screen-value-settings");
			context.getInput().moveCursor(60, 0);
			context.waitTicks(5);
			context.takeScreenshot("screen-value-settings-moved");
			context.getInput().releaseKey(options -> options.keyUse);
			context.waitForScreen(null);
			world.getConnection().waitForServerboundPackets();
			onServer((level, player) -> {
				int speed = ((CreativeMotorBlockEntity) level.getBlockEntity(TARGET)).generatedSpeed.getValue();
				if (speed == CreativeMotorBlockEntity.DEFAULT_SPEED) {
					problem("value-settings: the motor's speed is still " + speed);
				}
			});
		} catch (RuntimeException | Error e) {
			e.printStackTrace();
			problem("value-settings: " + e);
			context.setScreen(() -> null);
		}
	}

	private void use() {
		context.getInput().lookAt(TARGET);
		context.waitTick();
		context.getInput().pressKey(options -> options.keyUse);
	}

	private void block(BlockState state, Class<? extends Screen> screen) {
		place(state);
		open(name(state.getBlock().asItem().getDefaultInstance()), screen, this::use);
	}

	private void item(ItemStack stack, Class<? extends Screen> screen) {
		onServer((level, player) -> player.getInventory().setSelectedItem(stack.copy()));
		context.waitTicks(5);
		open(name(stack), screen, () -> context.getInput().pressKey(options -> options.keyUse));
	}

	private static String name(ItemStack stack) {
		return stack.getItem().toString().replace("create:", "").replace('_', '-');
	}

	private void place(BlockState state) {
		onServer((level, player) -> {
			player.getInventory().setSelectedItem(ItemStack.EMPTY);
			level.setBlock(TARGET.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(TARGET, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		});
		context.waitTicks(5);
	}

	private void open(String name, Class<? extends Screen> screen, Runnable action) {
		try {
			action.run();
			context.waitForScreen(screen);
			context.waitTicks(10);
			context.takeScreenshot("screen-" + name);
		} catch (RuntimeException | Error e) {
			String shown = context.computeOnClient(client -> String.valueOf(client.gui.screen()));
			e.printStackTrace();
			context.takeScreenshot("screen-" + name + "-failed");
			problem("%s: %s, open is %s".formatted(name, e, shown));
		}
		context.runOnClient(client -> {
			if (client.gui.screen() != null) {
				client.gui.screen().onClose();
			}
			client.gui.setScreen(null);
		});
		context.waitTicks(5);
	}

	private static FactoryPanelBlockEntity gauge(ServerLevel level) {
		return (FactoryPanelBlockEntity) level.getBlockEntity(TARGET);
	}

	private static ServerFactoryPanelBehaviour panel(ServerLevel level) {
		return gauge(level).panels.get(PanelSlot.BOTTOM_LEFT);
	}

	private void onServer(ServerAction action) {
		world.getServer().runOnServer(server -> action.run(server.overworld(), server.getPlayerList().getPlayers().getFirst()));
	}

	private interface ServerAction {
		void run(ServerLevel level, ServerPlayer player);
	}
}
