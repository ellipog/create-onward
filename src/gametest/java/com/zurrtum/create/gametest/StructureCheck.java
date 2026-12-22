package com.zurrtum.create.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.Map;
import java.util.Set;

/**
 * Finds the parts of a saved structure that the mod doesn't understand.
 */
public class StructureCheck {
	/** Saved data that is no loss, by the end of its path. */
	private static final Set<String> OBSOLETE = Set.of(
		// Read, but saved as a block state
		"create:mechanical_pump.Reversed",
		// Only animate, and are saved without this key
		"Tanks[].Level",
		"Sections[].Transition",
		// Create doesn't read this anymore either
		"create:water_wheel.Flows"
	);

	/** Finds blocks in the palette that would be loaded as air. */
	public static void findUnknownBlocks(String name, CompoundTag structure, Map<String, String> problems) {
		for (Tag tag : structure.getListOrEmpty("palette")) {
			CompoundTag block = (CompoundTag) tag;
			String id = block.getStringOr("id", "no id: " + block);
			// Create's items/brass_tunnel_single_split.nbt really says that. The lever is missing there too.
			if (id.equals("minecrarft:lever")) {
				continue;
			}
			if (!BuiltInRegistries.BLOCK.containsKey(Identifier.parse(id))) {
				problems.putIfAbsent(id, "no such block, in " + name);
			}
		}
	}

	/**
	 * Loads every block entity of a structure and saves it again. A key that is gone afterwards was never read.
	 */
	public static void findUnreadData(
		String name,
		CompoundTag structure,
		Level level,
		BlockPos pos,
		Map<String, String> unread
	) {
		ListTag palette = structure.getListOrEmpty("palette");
		for (Tag tag : structure.getListOrEmpty("blocks")) {
			CompoundTag block = (CompoundTag) tag;
			CompoundTag nbt = block.getCompoundOrEmpty("nbt");
			String id = nbt.getStringOr("id", "");
			BlockState state = NbtUtils.readBlockState(
				BuiltInRegistries.BLOCK,
				palette.getCompoundOrEmpty(block.getIntOr("state", 0))
			);
			if (!id.startsWith("create:") || !(state.getBlock() instanceof EntityBlock provider)) {
				continue;
			}
			// Placing a structure doesn't look at the saved name either
			BlockEntity blockEntity = provider.newBlockEntity(pos, state);
			if (blockEntity == null) {
				unread.putIfAbsent(id, state + " has no block entity, in " + name);
				continue;
			}
			blockEntity.setLevel(level);
			ProblemReporter.Collector problems = new ProblemReporter.Collector();
			blockEntity.loadWithComponents(TagValueInput.create(problems, level.registryAccess(), nbt));
			if (problems.hasAnyProblems()) {
				unread.putIfAbsent(id + " " + problems.getReport(), "in " + name);
			}
			nbt.remove("id");
			compare(id, name, nbt, blockEntity.saveWithFullMetadata(level.registryAccess()), unread);
		}
	}

	private static void compare(String path, String structure, Tag before, Tag after, Map<String, String> unread) {
		if (before instanceof CompoundTag compound) {
			if (after instanceof StringTag && compound.size() == 1 && compound.values().contains(after)) {
				// block states and texts are saved as a bare string when there is nothing else to them
				return;
			}
			if (after instanceof StringTag(String id) && id.equals(compound.getStringOr("id", ""))) {
				// also when all of its properties have their default value
				BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, compound);
				if (state == state.getBlock().defaultBlockState()) {
					return;
				}
			}
			CompoundTag saved = after instanceof CompoundTag other ? other : new CompoundTag();
			for (String key : compound.keySet()) {
				if (saved.contains(key)) {
					compare(path + "." + key, structure, compound.get(key), saved.get(key), unread);
				} else if (!isNothing(compound.get(key)) && OBSOLETE.stream().noneMatch((path + "." + key)::endsWith)) {
					String value = compound.get(key).toString();
					unread.putIfAbsent(path + "." + key, value.substring(0, Math.min(value.length(), 160)) + " in " + structure);
				}
			}
		} else if (before instanceof ListTag list && after instanceof ListTag saved) {
			if (isNothing(list) && isNothing(saved)) {
				return;
			}
			if (list.size() != saved.size()) {
				unread.putIfAbsent(path, "%s became %s in %s".formatted(list, saved, structure));
				return;
			}
			for (int i = 0; i < list.size(); i++) {
				compare(path + "[]", structure, list.get(i), sameSide(list.get(i), saved, saved.get(i)), unread);
			}
		}
	}

	/** Sided filters are saved in any order. */
	private static Tag sameSide(Tag entry, ListTag saved, Tag otherwise) {
		if (!(entry instanceof CompoundTag compound) || !compound.contains("Side")) {
			return otherwise;
		}
		return saved.stream()
			.filter(tag -> tag instanceof CompoundTag other && compound.get("Side").equals(other.get("Side")))
			.findFirst()
			.orElse(otherwise);
	}

	private static boolean isNothing(Tag tag) {
		return switch (tag) {
			case NumericTag number -> number.doubleValue() == 0;
			case StringTag string -> string.value().isEmpty();
			case CollectionTag list -> list.stream().allMatch(StructureCheck::isNothing);
			case CompoundTag compound -> compound.values().stream().allMatch(StructureCheck::isNothing);
			default -> false;
		};
	}
}
