package com.zurrtum.create.gametest.tests;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import com.zurrtum.create.gametest.StructureCheck;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class TestStructures extends CreateGameTests {
	/**
	 * A test with a part the mod doesn't read would run against something other than what the structure holds.
	 */
	@GameTest
	public void structuresAreRead(CreateGameTestHelper helper) throws IOException, CommandSyntaxException {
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
			StructureCheck.findUnknownBlocks(name, structure, unread);
			StructureCheck.findUnreadData(name, structure, level, pos, unread);
		}
		if (!unread.isEmpty()) {
			unread.forEach((path, value) -> System.out.println("UNREAD " + path + " = " + value));
			helper.fail(unread.size() + " saved values are not read, see the log");
		}
		helper.succeed();
	}
}
