package com.zurrtum.create.gametest;

import com.zurrtum.create.datafix.StructureUpdater;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Turns the test structures of Create for NeoForge 1.21.1 into structures this port can load.
 */
public class StructureConverter {
	public static void main(String[] args) throws IOException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Path from = Path.of(args[0]);
		Path to = Path.of(args[1]);
		List<Path> files;
		try (Stream<Path> walk = Files.walk(from)) {
			files = walk.filter(file -> file.toString().endsWith(".nbt")).sorted().toList();
		}
		for (Path file : files) {
			String name = from.relativize(file).toString().replace(".nbt", ".snbt");
			Path output = to.resolve(name);
			Files.createDirectories(output.getParent());
			Files.writeString(output, NbtUtils.structureToSnbt(convert(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()))) + "\n");
		}
		System.out.println("Converted " + files.size() + " structures");
	}

	private static CompoundTag convert(CompoundTag structure) {
		for (Tag block : structure.getListOrEmpty("blocks")) {
			CompoundTag nbt = ((CompoundTag) block).getCompoundOrEmpty("nbt");
			if (nbt.getStringOr("id", "").startsWith("create:")) {
				forgetOldItemData(nbt);
			}
		}
		return StructureUpdater.update(structure, NbtUtils.getDataVersion(structure, 500));
	}

	/**
	 * Create for NeoForge ignores the count and tag of items saved before 1.20.5, so the tests expect them to be gone.
	 */
	private static void forgetOldItemData(Tag tag) {
		if (tag instanceof CompoundTag compound) {
			if (compound.contains("id") && compound.contains("Count")) {
				compound.putByte("Count", (byte) 1);
				compound.remove("tag");
			}
			compound.values().forEach(StructureConverter::forgetOldItemData);
		} else if (tag instanceof ListTag list) {
			list.forEach(StructureConverter::forgetOldItemData);
		}
	}
}
