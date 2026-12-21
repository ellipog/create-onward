package com.zurrtum.create.gametest.tests;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class TestStructures extends CreateGameTests {
	/**
	 * Loads every block entity of the test structures and saves it again. A key that is gone afterwards was never read,
	 * so its test would run against something other than what the structure holds.
	 */
	@GameTest
	public void blockEntityDataIsRead(CreateGameTestHelper helper) throws IOException, CommandSyntaxException {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(BlockPos.ZERO);
		Map<String, String> unread = new TreeMap<>();
		Map<Identifier, Resource> structures = level.getServer().getResourceManager()
			.listResources("gametest/structure", id -> id.getNamespace().equals("create") && id.getPath().endsWith(".snbt"));
		for (Map.Entry<Identifier, Resource> entry : structures.entrySet()) {
			CompoundTag structure;
			try (BufferedReader reader = entry.getValue().openAsReader()) {
				structure = NbtUtils.snbtToStructure(reader.lines().collect(Collectors.joining("\n")));
			}
			String name = entry.getKey().getPath().replace("gametest/structure/", "").replace(".snbt", "");
			ListTag palette = structure.getListOrEmpty("palette");
			for (Tag tag : structure.getListOrEmpty("blocks")) {
				CompoundTag block = (CompoundTag) tag;
				CompoundTag nbt = block.getCompoundOrEmpty("nbt");
				String id = nbt.getStringOr("id", "");
				if (!id.startsWith("create:")) {
					continue;
				}
				BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, palette.getCompoundOrEmpty(block.getIntOr("state", 0)));
				BlockEntityType<?> type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(Identifier.parse(id));
				if (type == null) {
					unread.putIfAbsent(id, "no such block entity, in " + name);
					continue;
				}
				BlockEntity blockEntity = type.create(pos, state);
				blockEntity.setLevel(level);
				ProblemReporter.Collector problems = new ProblemReporter.Collector();
				blockEntity.loadWithComponents(TagValueInput.create(problems, level.registryAccess(), nbt));
				if (problems.hasAnyProblems()) {
					unread.putIfAbsent(id + " " + problems.getReport(), "in " + name);
				}
				compare(id, name, nbt, blockEntity.saveWithFullMetadata(level.registryAccess()), unread);
			}
		}
		if (!unread.isEmpty()) {
			unread.forEach((path, value) -> System.out.println("UNREAD " + path + " = " + value));
			helper.fail(unread.size() + " saved values are not read, see the log");
		}
		helper.succeed();
	}

	private static void compare(String path, String structure, Tag before, Tag after, Map<String, String> unread) {
		if (before instanceof CompoundTag compound) {
			CompoundTag saved = after instanceof CompoundTag other ? other : new CompoundTag();
			for (String key : compound.keySet()) {
				if (saved.contains(key)) {
					compare(path + "." + key, structure, compound.get(key), saved.get(key), unread);
				} else {
					String value = compound.get(key).toString();
					unread.putIfAbsent(path + "." + key, value.substring(0, Math.min(value.length(), 160)) + " in " + structure);
				}
			}
		} else if (before instanceof ListTag list && after instanceof ListTag saved) {
			if (list.size() != saved.size()) {
				unread.putIfAbsent(path, "%s became %s in %s".formatted(list, saved, structure));
				return;
			}
			for (int i = 0; i < list.size(); i++) {
				compare(path + "[]", structure, list.get(i), saved.get(i), unread);
			}
		}
	}
}
