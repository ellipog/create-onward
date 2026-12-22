package com.zurrtum.create.gametest.tests;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.zurrtum.create.AllDynamicRegistries;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Codecs pass over keys they don't know. This puts nonsense in place of each value in the mod's data files, and leaves it out: where a file
 * still reads and comes to the same, nothing reads that value.
 */
public class TestData extends CreateGameTests {
	private static final List<JsonElement> NONSENSE = nonsense();

	private static List<JsonElement> nonsense() {
		JsonArray list = new JsonArray();
		list.add(new JsonArray());
		JsonObject object = new JsonObject();
		object.add("?!", new JsonArray());
		return List.of(new JsonPrimitive(-12345.5), new JsonPrimitive("?!"), list, object);
	}

	@GameTest(maxTicks = 20000)
	public void dataIsRead(CreateGameTestHelper helper) throws IOException {
		MinecraftServer server = helper.getLevel().getServer();
		RegistryOps<JsonElement> ops = server.reloadableRegistries().lookup().createSerializationContext(JsonOps.INSTANCE);
		List<RegistryDataLoader.RegistryData<?>> registries = new ArrayList<>(RegistryDataLoader.WORLD_REGISTRIES);
		registries.addAll(RegistryDataLoader.RELOADABLE_REGISTRIES);
		for (RegistryDataLoader.RegistryData<?> registry : AllDynamicRegistries.ALL) {
			if (registries.stream().noneMatch(one -> one.key().equals(registry.key()))) {
				registries.add(registry);
			}
		}
		Map<String, String> unread = new TreeMap<>();
		int files = 0;
		for (RegistryDataLoader.RegistryData<?> registry : registries) {
			String folder = Registries.elementsDirPath(registry.key());
			Map<Identifier, Resource> resources = FileToIdConverter.registry(registry.key()).listMatchingResources(server.getResourceManager());
			for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
				if (!entry.getKey().getNamespace().equals("create")) {
					continue;
				}
				JsonElement json;
				try (BufferedReader reader = entry.getValue().openAsReader()) {
					json = JsonParser.parseReader(reader);
				}
				files++;
				String name = entry.getKey().getPath();
				String error = error(registry.elementCodec(), ops, json);
				if (error != null) {
					if (!json.isJsonObject() || !json.getAsJsonObject().has("fabric:load_conditions")) {
						unread.put(name, error);
					}
					continue;
				}
				findUnread(registry.elementCodec(), ops, json, json, name, unread);
			}
			System.out.println("DATA " + folder + " " + resources.size());
		}
		System.out.println("DATA files " + files);
		if (!unread.isEmpty()) {
			unread.forEach((path, value) -> System.out.println("UNREAD " + path + " = " + value));
			helper.fail(unread.size() + " values in data files are not read, see the log");
		}
		helper.succeed();
	}

	private static String error(Codec<?> codec, RegistryOps<JsonElement> ops, JsonElement json) {
		try {
			return codec.parse(ops, json).error().map(DataResult.Error::message).orElse(null);
		} catch (RuntimeException e) {
			return e.toString();
		}
	}

	private static <T> JsonElement encoded(Codec<T> codec, RegistryOps<JsonElement> ops, JsonElement json) {
		return codec.parse(ops, json).flatMap(value -> codec.encodeStart(ops, value)).result().orElse(JsonNull.INSTANCE);
	}

	private static void findUnread(
		Codec<?> codec,
		RegistryOps<JsonElement> ops,
		JsonElement whole,
		JsonElement part,
		String path,
		Map<String, String> unread
	) {
		if (part instanceof JsonArray list) {
			for (int i = 0; i < list.size(); i++) {
				findUnread(codec, ops, whole, list.get(i), path + "[" + i + "]", unread);
			}
		} else if (part instanceof JsonObject object) {
			for (String key : List.copyOf(object.keySet())) {
				if (key.startsWith("fabric:")) {
					continue;
				}
				JsonElement value = object.get(key);
				boolean read = false;
				for (JsonElement nonsense : NONSENSE) {
					object.add(key, nonsense);
					if (error(codec, ops, whole) != null) {
						read = true;
						break;
					}
				}
				if (!read) {
					object.remove(key);
					JsonElement without = encoded(codec, ops, whole);
					object.add(key, value);
					read = !encoded(codec, ops, whole).equals(without);
				}
				object.add(key, value);
				if (read) {
					findUnread(codec, ops, whole, value, path + "." + key, unread);
				} else {
					unread.put(path + "." + key, value.toString());
				}
			}
		}
	}
}
