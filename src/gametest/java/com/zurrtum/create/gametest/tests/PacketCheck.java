package com.zurrtum.create.gametest.tests;

import com.zurrtum.create.AllPackets;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * With {@code -Dcreate-onward.packets=<folder>}, reads the packets another server sent, as the client would, from each {@code .bin} in it
 * and writes what doesn't read to {@code report.txt} beside them. Each packet is its length as a little-endian int, that of its name as a
 * byte, its name and what's in it.
 * <p>
 * It reads the {@code payload CHANNEL HEX} lines of each {@code .txt} in there too, a server's test scripts, as the server would. A line has
 * to be just what a client writes for what it says. {@code sent.txt} says what that is.
 */
public class PacketCheck extends CreateGameTests {
	private static final Set<String> OWN = Set.of("report.txt", "sent.txt");
	private final Map<EntityType<?>, SynchedEntityData.DataItem<?>[]> slots = new HashMap<>();
	private final Map<String, Integer> read = new TreeMap<>();
	private final Map<String, Integer> wrong = new TreeMap<>();

	@GameTest(maxTicks = 20000)
	public void packetCheck(CreateGameTestHelper helper) throws IOException, ReflectiveOperationException {
		String folder = System.getProperty("create-onward.packets");
		if (folder == null) {
			helper.succeed();
			return;
		}
		ProtocolInfo<ClientGamePacketListener> protocol = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(helper.getLevel()
			.registryAccess()));
		Map<String, Integer> ids = new HashMap<>();
		GameProtocols.CLIENTBOUND_TEMPLATE.details().listPackets((type, id) -> ids.put(type.id().getPath(), id));
		List<Path> files;
		try (Stream<Path> all = Files.list(Path.of(folder))) {
			files = all.filter(path -> path.toString().endsWith(".bin")).sorted().toList();
		}
		for (Path file : files) {
			check(helper, protocol, ids, file);
		}
		List<Path> scripts;
		try (Stream<Path> all = Files.list(Path.of(folder))) {
			scripts = all.filter(path -> path.toString().endsWith(".txt") && !OWN.contains(path.getFileName().toString())).sorted().toList();
		}
		List<String> sent = new ArrayList<>();
		for (Path script : scripts) {
			checkSent(helper, script, sent);
		}
		if (!scripts.isEmpty()) {
			Files.write(Path.of(folder, "sent.txt"), sent);
		}
		List<String> lines = new ArrayList<>();
		wrong.forEach((what, count) -> lines.add("WRONG " + count + " " + what));
		read.forEach((name, count) -> lines.add("read " + count + " " + name));
		Files.write(Path.of(folder, "report.txt"), lines);
		helper.succeed();
	}

	private void check(
		CreateGameTestHelper helper,
		ProtocolInfo<ClientGamePacketListener> protocol,
		Map<String, Integer> ids,
		Path file
	) throws IOException, ReflectiveOperationException {
		String script = file.getFileName().toString();
		ByteBuffer in = ByteBuffer.wrap(Files.readAllBytes(file)).order(ByteOrder.LITTLE_ENDIAN);
		Map<Integer, EntityType<?>> entities = new HashMap<>();
		// What came for an entity before it did, which a client passes over. A player isn't told that they came
		// themselves, so what's left at the end is theirs.
		Map<Integer, List<SynchedEntityData.DataValue<?>>> early = new HashMap<>();
		while (in.hasRemaining()) {
			byte[] record = new byte[in.getInt()];
			in.get(record);
			int length = record[0] & 255;
			String name = new String(record, 1, length, StandardCharsets.UTF_8);
			ByteBuf body = Unpooled.buffer();
			VarInt.write(body, ids.get(name));
			body.writeBytes(record, 1 + length, record.length - 1 - length);
			if (name.equals("custom_payload")) {
				int channel = record[1 + length] & 255;
				name = new String(record, 2 + length, channel, StandardCharsets.UTF_8);
			}
			Packet<?> packet;
			try {
				packet = protocol.codec().decode(body);
			} catch (Exception e) {
				Throwable cause = e;
				while (cause.getCause() != null) {
					cause = cause.getCause();
				}
				wrong(script, name, e.getMessage() + " / " + cause);
				continue;
			}
			if (body.isReadable()) {
				wrong(script, name, body.readableBytes() + " bytes left over");
				continue;
			}
			read.merge(name, 1, Integer::sum);
			if (packet instanceof ClientboundAddEntityPacket added) {
				entities.put(added.getId(), added.getType());
				List<SynchedEntityData.DataValue<?>> before = early.remove(added.getId());
				if (before != null) {
					checkData(helper, script, added.getType(), before);
				}
			} else if (packet instanceof ClientboundRemoveEntitiesPacket removed) {
				removed.entityIds().forEach((int id) -> entities.remove(id));
			} else if (packet instanceof ClientboundSetEntityDataPacket data) {
				EntityType<?> type = entities.get(data.id());
				if (type == null) {
					early.computeIfAbsent(data.id(), id -> new ArrayList<>()).addAll(data.packedItems());
				} else {
					checkData(helper, script, type, data.packedItems());
				}
			}
		}
		for (List<SynchedEntityData.DataValue<?>> values : early.values()) {
			checkData(helper, script, EntityTypes.PLAYER, values);
		}
	}

	private void checkSent(CreateGameTestHelper helper, Path file, List<String> sent) throws IOException {
		String script = file.getFileName().toString();
		int number = 0;
		for (String line : Files.readAllLines(file)) {
			number++;
			String[] words = line.trim().split(" ");
			if (!words[0].equals("payload") || !words[1].startsWith("create:")) {
				continue;
			}
			String where = script + ":" + number;
			String name = words[1];
			String hex = words.length > 2 ? words[2] : "";
			var codec = AllPackets.C2S.entrySet().stream().filter(entry -> entry.getKey().id().toString().equals(name)).map(Map.Entry::getValue)
				.findFirst().orElse(null);
			if (codec == null) {
				wrong(where, name, "no client sends this");
				continue;
			}
			if (hex.length() % 2 != 0) {
				wrong(where, name, "half a byte");
				continue;
			}
			RegistryFriendlyByteBuf body = new RegistryFriendlyByteBuf(
				Unpooled.wrappedBuffer(HexFormat.of().parseHex(hex)),
				helper.getLevel().registryAccess()
			);
			RegistryFriendlyByteBuf again = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
			Packet<ServerGamePacketListener> packet;
			try {
				packet = codec.decode(body);
				codec.encode(again, packet);
			} catch (Exception | OutOfMemoryError e) {
				wrong(where, name, e.toString());
				continue;
			}
			if (body.isReadable()) {
				wrong(where, name, body.readableBytes() + " bytes left over");
			} else if (!ByteBufUtil.hexDump(again).equals(hex)) {
				wrong(where, name, "a client writes " + ByteBufUtil.hexDump(again));
			} else {
				read.merge(name, 1, Integer::sum);
			}
			sent.add(where + " " + packet);
		}
	}

	private void checkData(
		CreateGameTestHelper helper,
		String script,
		EntityType<?> type,
		List<SynchedEntityData.DataValue<?>> values
	) throws ReflectiveOperationException {
		SynchedEntityData.DataItem<?>[] known = slotsOf(helper, type);
		for (SynchedEntityData.DataValue<?> value : values) {
			String where = "set_entity_data " + BuiltInRegistries.ENTITY_TYPE.getKey(type) + " slot " + value.id();
			if (value.id() >= known.length) {
				wrong(script, where, "no such slot");
			} else if (known[value.id()].getAccessor().serializer() != value.serializer()) {
				wrong(
					script,
					where,
					"serializer " + EntityDataSerializers.getSerializedId(value.serializer()) + ", not " + EntityDataSerializers.getSerializedId(known[value.id()].getAccessor()
						.serializer())
				);
			}
		}
	}

	private void wrong(String script, String name, String why) {
		String text = script + " " + name + ": " + why;
		wrong.merge(text.length() > 400 ? text.substring(0, 400) : text, 1, Integer::sum);
	}

	private SynchedEntityData.DataItem<?>[] slotsOf(CreateGameTestHelper helper, EntityType<?> type) throws ReflectiveOperationException {
		SynchedEntityData.DataItem<?>[] known = slots.get(type);
		if (known == null) {
			Entity entity = type == EntityTypes.PLAYER ? helper.makeMockPlayer(GameType.SURVIVAL) : type.create(helper.getLevel(), EntitySpawnReason.LOAD);
			Field items = SynchedEntityData.class.getDeclaredField("itemsById");
			items.setAccessible(true);
			known = (SynchedEntityData.DataItem<?>[]) items.get(entity.getEntityData());
			slots.put(type, known);
		}
		return known;
	}
}
