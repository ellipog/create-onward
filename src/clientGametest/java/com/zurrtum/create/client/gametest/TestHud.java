package com.zurrtum.create.client.gametest;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.infrastructure.itemGroup.FabricCreativeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/**
 * Creative tabs, tooltips and what goggles show.
 */
public class TestHud extends ClientTest {
	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode creative @a");
		context.waitTicks(5);
		tabs(context);
		tooltips(context, "plain");
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.getInput().holdShift();
		context.waitTicks(2);
		tooltips(context, "shift");
		context.getInput().releaseShift();
		context.getInput().holdControl();
		context.waitTicks(2);
		tooltips(context, "control");
		context.getInput().releaseControl();
		context.setScreen(() -> null);
		goggles(context, world);
	}

	private void tabs(ClientGameTestContext context) {
		List<CreativeModeTab> tabs = BuiltInRegistries.CREATIVE_MODE_TAB.entrySet().stream()
			.filter(entry -> entry.getKey().identifier().getNamespace().equals("create"))
			.map(java.util.Map.Entry::getValue)
			.toList();
		if (tabs.isEmpty()) {
			problem("no creative tabs");
		}
		for (int i = 0; i < tabs.size(); i++) {
			CreativeModeTab tab = tabs.get(i);
			context.setScreen(() -> {
				Minecraft client = Minecraft.getInstance();
				return new CreativeModeInventoryScreen(client.player, client.level.enabledFeatures(), false);
			});
			context.waitTicks(3);
			context.runOnClient(client -> open((CreativeModeInventoryScreen) client.gui.screen(), tab));
			context.getInput().setCursorPos(500, 260);
			context.waitTicks(3);
			context.takeScreenshot("hud-tab-" + i);
			int shown = tab.getDisplayItems().size();
			System.out.println("TAB " + tab.getDisplayName().getString() + " has " + shown + " items");
			if (shown < 100) {
				problem("only " + shown + " items in the tab " + tab.getDisplayName().getString());
			}
		}
		context.setScreen(() -> null);
	}

	private static void open(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
		FabricCreativeInventoryScreen pages = (FabricCreativeInventoryScreen) screen;
		pages.fabric_switchToPage(pages.fabric_getPage(tab));
		try {
			var select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
			select.setAccessible(true);
			select.invoke(screen, tab);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void tooltips(ClientGameTestContext context, String keys) {
		context.runOnClient(client -> BuiltInRegistries.ITEM.entrySet().stream()
			.filter(entry -> entry.getKey().identifier().getNamespace().equals("create"))
			.forEach(entry -> {
				ItemStack stack = new ItemStack(entry.getValue());
				for (TooltipFlag flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
					try {
						String text = String.join("\n", stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, flag)
							.stream().map(line -> line.getString()).toList());
						if (text.contains("create.") || text.contains("item.create") || text.contains("block.create")) {
							problem("untranslated tooltip (" + keys + ") of " + entry.getKey().identifier() + ": " + text.replace('\n', '|'));
						}
					} catch (RuntimeException | Error e) {
						e.printStackTrace();
						problem("tooltip (" + keys + ") of " + entry.getKey().identifier() + ": " + e);
					}
				}
			}));
	}

	private void goggles(ClientGameTestContext context, TestSingleplayerContext world) {
		BlockPos motor = floor(0, 3);
		world.getServer().runOnServer(server -> {
			server.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.HEAD, new ItemStack(AllItems.GOGGLES));
			var level = server.overworld();
			level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
			level.setBlockAndUpdate(motor.above(), AllBlocks.STRESSOMETER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
			level.setBlock(floor(2, 3), AllBlocks.FLUID_TANK.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlockAndUpdate(floor(-2, 3), AllBlocks.DEPOT.defaultBlockState());
			level.setBlockAndUpdate(floor(-3, 3), Blocks.STONE.defaultBlockState());
		});
		moveTo(world, 0.5, FLOOR, 0.5, 0, 0);
		context.waitTicks(20);
		for (BlockPos pos : List.of(motor, motor.above(), floor(2, 3))) {
			context.getInput().lookAt(pos);
			context.waitTicks(15);
			context.takeScreenshot("hud-goggles-" + BuiltInRegistries.BLOCK.getKey(
				context.computeOnClient(client -> client.level.getBlockState(pos).getBlock())).getPath());
		}
		context.getInput().pressKey(options -> options.keyTogglePerspective);
		context.getInput().pressKey(options -> options.keyTogglePerspective);
		context.waitTicks(5);
		context.takeScreenshot("hud-goggles-worn");
		context.getInput().pressKey(options -> options.keyTogglePerspective);
	}
}
