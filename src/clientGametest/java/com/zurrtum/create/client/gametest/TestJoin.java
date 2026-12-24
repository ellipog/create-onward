package com.zurrtum.create.client.gametest;

import com.zurrtum.create.AllPackets;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;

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
 * entity create:package       prints the nearest entity of a type: where it is and what's synced of it
 * payload create:x 00{create:package}01   sends a packet of the mod's, with the number of the nearest entity of a type in it
 * until 1 120 2               waits for a block to be there, and joins again where the connection's lost before
 * </pre>
 */
public class TestJoin implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		String address = System.getProperty("create-onward.joinServer");
		if (address == null) {
			return;
		}
		System.out.println("TEST TestJoin " + address);
		connect(context, address);
		try {
			for (String line : Files.readAllLines(Path.of(System.getProperty("create-onward.joinScript")))) {
				if (line.isBlank() || line.startsWith("#")) {
					continue;
				}
				System.out.println("JOIN > " + line);
				if (line.startsWith("until ")) {
					until(context, address, pos(line.split(" ")));
				} else {
					run(context, line, line.split(" "));
				}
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

	private static void connect(ClientGameTestContext context, String address) {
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
	}

	private static void until(ClientGameTestContext context, String address, BlockPos pos) {
		while (true) {
			context.waitFor(
				client -> client.level == null || client.player == null || !client.level.getBlockState(pos).isAir(),
				ClientGameTestContext.NO_TIMEOUT
			);
			if (context.computeOnClient(client -> client.level != null && client.player != null)) {
				return;
			}
			context.waitTicks(20);
			System.out.println("JOIN LOST " + context.computeOnClient(TestJoin::screen));
			connect(context, address);
		}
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
			case "payload" -> context.runOnClient(client -> client.player.connection.send(packet(client, words[1], words[2])));
			case "screen" -> System.out.println("JOIN " + context.computeOnClient(client -> screen(client)));
			case "entity" -> System.out.println("JOIN " + context.computeOnClient(client -> entity(client, words[1])));
			default -> throw new AssertionError("Unknown line: " + line);
		}
	}

	private static BlockPos pos(String[] words) {
		return new BlockPos(Integer.parseInt(words[1]), Integer.parseInt(words[2]), Integer.parseInt(words[3]));
	}

	private static Packet<?> packet(Minecraft client, String channel, String text) {
		int from = text.indexOf('{');
		String hex = text;
		if (from >= 0) {
			int to = text.indexOf('}');
			hex = text.substring(0, from) + HexFormat.of().toHexDigits(nearest(client, text.substring(from + 1, to)).getId()) + text.substring(to + 1);
		}
		RegistryFriendlyByteBuf bytes = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(HexFormat.of().parseHex(hex)), client.level.registryAccess());
		return AllPackets.C2S.entrySet().stream().filter(entry -> entry.getKey().id().toString().equals(channel)).findFirst().orElseThrow().getValue()
			.decode(bytes);
	}

	private static Entity nearest(Minecraft client, String type) {
		Entity nearest = null;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (EntityType.getKey(entity.getType()).toString().equals(type) && (nearest == null || entity.distanceToSqr(client.player) < nearest.distanceToSqr(
				client.player))) {
				nearest = entity;
			}
		}
		return nearest;
	}

	private static String entity(Minecraft client, String type) {
		Entity nearest = nearest(client, type);
		if (nearest == null) {
			return "no " + type;
		}
		List<SynchedEntityData.DataValue<?>> data = nearest.getEntityData().getNonDefaultValues();
		return type + " " + nearest.position() + " rides " + nearest.getVehicle() + ", ridden by " + nearest.getPassengers() + " " + (data == null ? "" : data);
	}

	private static String screen(Minecraft client) {
		return client.gui.screen() == null ? "none" :
			client.gui.screen().getClass().getSimpleName() + " " + client.gui.screen().getNarrationMessage().getString();
	}
}
