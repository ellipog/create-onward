package com.zurrtum.create.gametest;

import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Turns the test structures of Create for NeoForge 1.21.1 into structures this port can load.
 * Vanilla's data fixers handle everything but the data of Create's own block entities, which the port saves differently.
 */
public class StructureConverter {
	/**
	 * 1.21.1 is where Create for NeoForge reads its block entities, no matter which version saved the structure.
	 */
	private static final int CREATE_DATA_VERSION = 3955;
	private static final int MILLIBUCKETS_TO_DROPLETS = 81;
	private static final int CHEST_SIZE = 27 * 64;

	private static final Set<String> ITEMS = Set.of("Item", "HeldItem", "Filter", "StackToDistribute");
	private static final Set<String> ITEM_LISTS = Set.of("Items", "Overflow");
	private static final Set<String> TEXTS = Set.of("Text", "CustomText");
	private static final Set<String> DIRECTIONS = Set.of("Side", "InDirection", "StackEnteredFrom", "PreferredSpoutput");
	private static final Set<String> DIRECTION_LISTS = Set.of("Flaps", "Sides", "DisabledSpoutput");
	private static final Set<String> ENUMS = Set.of("Casing", "State", "Mode", "PrintStage", "Modifier");
	/**
	 * Written back within a tick or two of loading.
	 */
	private static final Set<String> DROPPED = Set.of(
		"Targets",
		"FilteredTargets",
		"RawCustomText",
		"OpenEnd",
		"GroupedItems"
	);

	/**
	 * Display sources in the test structures that were renamed.
	 */
	private static final Map<String, String> DISPLAY_SOURCES = Map.of(
		"depot_source_combine_item_names", "item_names",
		"content_observer_source_count_items", "count_items"
	);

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
		int version = NbtUtils.getDataVersion(structure, 500);
		structure = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), structure, version);
		for (Tag block : structure.getListOrEmpty("blocks")) {
			((CompoundTag) block).getCompound("nbt").ifPresent(StructureConverter::convertBlockEntity);
		}
		for (Tag entity : structure.getListOrEmpty("entities")) {
			((CompoundTag) entity).getCompound("nbt").ifPresent(StructureConverter::convertEntity);
		}
		return NbtUtils.addCurrentDataVersion(structure);
	}

	private static void convertEntity(CompoundTag nbt) {
		if (nbt.getStringOr("id", "").equals("create:super_glue")) {
			ListTag box = new ListTag();
			box.addAll(nbt.getListOrEmpty("From"));
			box.addAll(nbt.getListOrEmpty("To"));
			nbt.put("Box", box);
			nbt.remove("From");
			nbt.remove("To");
		}
	}

	private static void convertBlockEntity(CompoundTag nbt) {
		String id = nbt.getStringOr("id", "");
		if (!id.startsWith("create:")) {
			return;
		}
		convertValues(nbt);
		switch (id) {
			case "create:fluid_tank", "create:creative_fluid_tank" -> replace(nbt, "TankContent", "Fluid", fluid(nbt.getCompoundOrEmpty("TankContent")));
			case "create:hose_pulley" -> replace(nbt, "Tank", "Fluid", fluid(nbt.getCompoundOrEmpty("Tank")));
			case "create:depot", "create:weighted_ejector", "create:track_station" -> replace(nbt, "OutputBuffer", "Inventory", items(nbt, "OutputBuffer"));
			case "create:item_vault", "create:schematicannon" -> nbt.put("Inventory", items(nbt, "Inventory"));
			case "create:mechanical_crafter" -> replace(nbt, "Inventory", "Stack", first(items(nbt, "Inventory")));
			case "create:deployer" -> {
				CompoundTag inventory = new CompoundTag();
				inventory.put("Inventory", nbt.getListOrEmpty("Inventory"));
				nbt.put("Inventory", inventory);
			}
			case "create:millstone" -> {
				ListTag items = items(nbt, "InputInventory");
				if (items.isEmpty()) {
					items.add(new CompoundTag());
				}
				items.addAll(items(nbt, "OutputInventory"));
				nbt.remove("InputInventory");
				replace(nbt, "OutputInventory", "Inventory", items);
			}
			case "create:crushing_wheel_controller", "create:saw" -> {
				CompoundTag inventory = nbt.getCompoundOrEmpty("Inventory");
				nbt.put("Inventory", items(nbt, "Inventory"));
				for (String key : List.of("ProcessingTime", "RecipeTime", "AppliedRecipe")) {
					if (inventory.contains(key)) {
						nbt.put(key, inventory.get(key));
					}
				}
			}
			case "create:basin" -> {
				CompoundTag inventory = new CompoundTag();
				inventory.put("Input", items(nbt, "InputItems"));
				inventory.put("Output", items(nbt, "OutputItems"));
				nbt.remove("OutputItems");
				replace(nbt, "InputItems", "Inventory", inventory);
			}
			case "create:display_link" -> {
				CompoundTag source = nbt.getCompoundOrEmpty("Source");
				String type = source.getStringOr("Id", "").replace("create:", "");
				if (DISPLAY_SOURCES.containsKey(type)) {
					source.putString("Id", "create:" + DISPLAY_SOURCES.get(type));
				}
			}
			case "create:mechanical_arm" -> nbt.getString("Phase").ifPresent(phase -> nbt.putString("Phase", phase.toLowerCase(Locale.ROOT)));
			case "create:sequenced_gearshift" -> {
				for (Tag instruction : nbt.getListOrEmpty("Instructions")) {
					CompoundTag compound = (CompoundTag) instruction;
					compound.putString("Type", compound.getStringOr("Type", "").toLowerCase(Locale.ROOT));
				}
			}
			case "create:stockpile_switch" -> {
				// Saved as a share of the inventory before amounts were used, and only for a chest
				nbt.getFloat("OnAbove").ifPresent(share -> nbt.putInt("OnAboveAmount", (int) (share * CHEST_SIZE)));
				nbt.getFloat("OffBelow").ifPresent(share -> nbt.putInt("OffBelowAmount", (int) (share * CHEST_SIZE)));
				nbt.remove("OnAbove");
				nbt.remove("OffBelow");
				// Only a tank reaches 8000 here, the other switches watch items
				if (nbt.getIntOr("CurrentMaxAmount", 0) == 8000) {
					for (String key : List.of("OnAboveAmount", "OffBelowAmount", "CurrentAmount", "CurrentMaxAmount")) {
						nbt.putInt(key, nbt.getIntOr(key, 0) * MILLIBUCKETS_TO_DROPLETS);
					}
				}
			}
			default -> {
			}
		}
		for (String key : List.of("Tanks", "InputTanks", "OutputTanks")) {
			for (Tag tank : nbt.getListOrEmpty(key)) {
				CompoundTag compound = (CompoundTag) tank;
				compound.put("TankContent", fluid(compound.getCompoundOrEmpty("TankContent")));
			}
		}
	}

	private static void convertValues(CompoundTag nbt) {
		for (String key : List.copyOf(nbt.keySet())) {
			Tag value = nbt.get(key);
			if (DROPPED.contains(key)) {
				nbt.remove(key);
			} else if (ITEMS.contains(key) && value instanceof CompoundTag item && !item.contains("Item")) {
				if (item.isEmpty()) {
					nbt.remove(key);
				} else {
					nbt.put(key, item(item));
				}
			} else if (key.equals("Inventory") && value instanceof ListTag || ITEM_LISTS.contains(key) && isItemList(value)) {
				ListTag items = new ListTag();
				for (Tag item : (ListTag) value) {
					items.add(item((CompoundTag) item));
				}
				nbt.put(key, items);
			} else if (TEXTS.contains(key) && value instanceof StringTag) {
				nbt.put(key, fix(References.TEXT_COMPONENT, value));
			} else if (DIRECTIONS.contains(key) && value instanceof NumericTag number) {
				nbt.putString(key, Direction.from3DDataValue(number.intValue()).getSerializedName());
			} else if (DIRECTION_LISTS.contains(key) && value instanceof CollectionTag directions) {
				ListTag names = new ListTag();
				for (Tag direction : directions) {
					names.add(StringTag.valueOf(Direction.from3DDataValue(((NumericTag) direction).intValue()).getSerializedName()));
				}
				nbt.put(key, names);
			} else if (ENUMS.contains(key) && value instanceof StringTag(String name)) {
				nbt.putString(key, name.toLowerCase(Locale.ROOT));
			} else {
				nbt.put(key, convertNested(value));
			}
		}
	}

	private static Tag convertNested(Tag value) {
		if (value instanceof CompoundTag compound) {
			if (compound.keySet().equals(Set.of("X", "Y", "Z"))) {
				return new IntArrayTag(new int[]{compound.getIntOr("X", 0), compound.getIntOr("Y", 0), compound.getIntOr("Z", 0)});
			}
			if (compound.contains("Name") && Set.of("Name", "Properties").containsAll(compound.keySet())) {
				return fix(References.BLOCK_STATE, compound);
			}
			convertValues(compound);
		} else if (value instanceof ListTag list) {
			ListTag converted = new ListTag();
			for (Tag element : list) {
				converted.add(convertNested(element));
			}
			return converted;
		}
		return value;
	}

	private static boolean isItemList(Tag value) {
		return value instanceof ListTag list && list.stream().allMatch(element -> element instanceof CompoundTag item && item.contains("id"));
	}

	/**
	 * Create for NeoForge ignores the count and tag of items saved before 1.20.5, so the tests expect them to be gone.
	 */
	private static Tag item(CompoundTag item) {
		if (!item.contains("count")) {
			item.putInt("count", 1);
		}
		item.remove("Count");
		item.remove("tag");
		// The port saves item tags with their #
		for (Tag entry : item.getCompoundOrEmpty("components").getListOrEmpty("create:attribute_filter_matched_attributes")) {
			CompoundTag attribute = ((CompoundTag) entry).getCompoundOrEmpty("attribute");
			if (attribute.getStringOr("type", "").equals("create:in_tag")) {
				attribute.putString("value", "#" + attribute.getStringOr("value", ""));
			}
		}
		return fix(References.ITEM_STACK, item);
	}

	private static Tag fix(TypeReference type, Tag value) {
		int current = SharedConstants.getCurrentVersion().dataVersion().version();
		return DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, value), CREATE_DATA_VERSION, current).getValue();
	}

	private static CompoundTag fluid(CompoundTag tank) {
		CompoundTag fluid = tank.getCompoundOrEmpty("Fluid");
		fluid.getInt("amount").ifPresent(amount -> fluid.putInt("amount", amount * MILLIBUCKETS_TO_DROPLETS));
		if (fluid.getStringOr("id", "").equals("minecraft:milk")) {
			fluid.putString("id", "create:milk");
		}
		return fluid;
	}

	private static ListTag items(CompoundTag nbt, String key) {
		ListTag items = new ListTag();
		for (Tag item : nbt.getCompoundOrEmpty(key).getListOrEmpty("Items")) {
			((CompoundTag) item).remove("Slot");
			items.add(item);
		}
		return items;
	}

	private static Tag first(ListTag items) {
		return items.isEmpty() ? new CompoundTag() : items.getFirst();
	}

	private static void replace(CompoundTag nbt, String key, String newKey, Tag value) {
		nbt.remove(key);
		if (value instanceof CompoundTag compound && compound.isEmpty()) {
			return;
		}
		nbt.put(newKey, value);
	}
}
