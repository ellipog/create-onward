package com.zurrtum.create.client.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Joins the server {@code -PjoinServer=<host:port>} and does what the lines of {@code -PjoinScript=<file>} say. Without a server, passes and does nothing.
 *
 * <pre>
 * command time set noon       runs a command
 * wait 20                     waits that many ticks
 * look 90 30                  turns to a yaw and a pitch
 * use 1 -60 2 up              right-clicks a block's side
 * hit 1 -60 2 up              starts to break a block
 * item                        uses the held item
 * hotbar 3                    selects a hotbar slot
 * click 5 0 PICKUP            clicks a slot of the open menu
 * close                       closes the open screen
 * shot name                   takes a screenshot
 * block 1 -60 2               prints a block's state and its block entity's data
 * screen                      prints the open screen
 * </pre>
 */
public class TestJoin implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		String address = System.getProperty("gearwright.joinServer");
		if (address == null) {
			return;
		}
		System.out.println("TEST TestJoin " + address);
		context.runOnClient(client -> ConnectScreen.startConnecting(
			new TitleScreen(),
			client,
			ServerAddress.parseString(address),
			new ServerData("Server", address, ServerData.Type.OTHER),
			false,
			null
		));
		context.waitFor(client -> client.player != null && client.level != null && client.gui.screen() == null, 2400);
		System.out.println("JOIN in the world");
		try {
			for (String line : Files.readAllLines(Path.of(System.getProperty("gearwright.joinScript")))) {
				if (line.isBlank() || line.startsWith("#")) {
					continue;
				}
				System.out.println("JOIN > " + line);
				run(context, line, line.split(" "));
				if (context.computeOnClient(client -> client.level == null)) {
					String why = context.computeOnClient(client -> screen(client));
					throw new AssertionError("Lost the connection after \"" + line + "\": " + why);
				}
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		context.runOnClient(client -> client.disconnectFromWorld(Component.empty()));
		context.waitFor(client -> client.level == null);
	}

	private static void run(ClientGameTestContext context, String line, String[] words) {
		switch (words[0]) {
			case "command" -> context.runOnClient(client -> client.player.connection.sendCommand(line.substring(8)));
			case "wait" -> context.waitTicks(Integer.parseInt(words[1]));
			case "look" -> context.runOnClient(client -> {
				client.player.setYRot(Float.parseFloat(words[1]));
				client.player.setXRot(Float.parseFloat(words[2]));
			});
			case "use" -> context.runOnClient(client -> {
				BlockPos pos = pos(words);
				Direction side = Direction.byName(words[4]);
				Vec3 at = Vec3.atCenterOf(pos).relative(side, 0.5);
				System.out.println("JOIN " + client.gameMode.useItemOn(
					client.player,
					InteractionHand.MAIN_HAND,
					new BlockHitResult(at, side, pos, false)
				));
			});
			case "hit" -> context.runOnClient(client -> client.gameMode.startDestroyBlock(
				pos(words),
				Direction.byName(words[4])
			));
			case "item" -> context.runOnClient(client -> System.out.println("JOIN " + client.gameMode.useItem(
				client.player,
				InteractionHand.MAIN_HAND
			)));
			case "hotbar" -> context.runOnClient(client -> client.player.getInventory()
				.setSelectedSlot(Integer.parseInt(words[1])));
			case "click" -> context.runOnClient(client -> client.gameMode.handleContainerInput(
				client.player.containerMenu.containerId,
				Integer.parseInt(words[1]),
				Integer.parseInt(words[2]),
				ContainerInput.valueOf(words[3]),
				client.player
			));
			case "close" -> context.runOnClient(client -> client.player.closeContainer());
			case "shot" -> System.out.println("JOIN " + context.takeScreenshot(words[1]));
			case "block" -> context.runOnClient(client -> {
				BlockPos pos = pos(words);
				BlockEntity entity = client.level.getBlockEntity(pos);
				System.out.println("JOIN " + client.level.getBlockState(pos) + (entity == null ? "" :
					" " + entity.saveWithoutMetadata(client.level.registryAccess())));
			});
			case "screen" -> System.out.println("JOIN " + context.computeOnClient(client -> screen(client)));
			default -> throw new AssertionError("Unknown line: " + line);
		}
	}

	private static BlockPos pos(String[] words) {
		return new BlockPos(Integer.parseInt(words[1]), Integer.parseInt(words[2]), Integer.parseInt(words[3]));
	}

	private static String screen(Minecraft client) {
		return client.gui.screen() == null ? "none" :
			client.gui.screen().getClass().getSimpleName() + " " + client.gui.screen().getNarrationMessage().getString();
	}
}
