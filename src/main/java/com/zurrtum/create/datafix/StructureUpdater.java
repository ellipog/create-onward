package com.zurrtum.create.datafix;

import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.serialization.Dynamic;
import com.zurrtum.create.content.logistics.factoryBoard.PanelSlot;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Brings saved structures up to date, such as schematics.
 * Vanilla's data fixers handle everything but the data of Create's own blocks, which Create for NeoForge saves differently.
 */
public class StructureUpdater {
    /**
     * The newest version of Minecraft that Create for NeoForge runs on, 1.21.1.
     */
    private static final int LAST_NEOFORGE_VERSION = 3955;
    /**
     * Items have components from this version on, 1.20.5.
     */
    private static final int COMPONENTS_VERSION = 3837;
    private static final int MILLIBUCKETS_TO_DROPLETS = 81;
    private static final int CHEST_SIZE = 27 * 64;

    private static final Set<String> ITEMS = Set.of(
        "Item",
        "HeldItem",
        "Filter",
        "StackToDistribute",
        "HeldBox",
        "InsertedBox",
        "FrequencyFirst",
        "FrequencyLast",
        "MissingItem"
    );
    private static final Set<String> ITEM_LISTS = Set.of("Items", "Overflow", "Categories", "Compartments");
    private static final Set<String> GAUGES = Set.of("LinkedGauges", "Targeting");
    private static final Set<String> GAUGE_CONNECTIONS = Set.of("TargetedBy", "TargetedByLinks");
    private static final Set<String> TEXTS = Set.of("Text", "CustomText");
    private static final Set<String> DIRECTIONS = Set.of(
        "Side",
        "InDirection",
        "StackEnteredFrom",
        "PreferredSpoutput",
        "Ringing"
    );
    private static final Set<String> DIRECTION_LISTS = Set.of("Flaps", "Sides", "DisabledSpoutput");
    private static final Set<String> ENUMS = Set.of(
        "Animation",
        "Casing",
        "DoorControl",
        "Dye",
        "Mode",
        "Modifier",
        "Overlay",
        "PrintStage",
        "State"
    );
    /**
     * Worked out again within a tick or two of loading, or only of use in the world they were saved in.
     */
    private static final Set<String> DROPPED = Set.of(
        "Targets",
        "FilteredTargets",
        "RawCustomText",
        "OpenEnd",
        "GroupedItems",
        "LastSummary",
        "Migrate"
    );

    /**
     * Display sources that were renamed.
     */
    private static final Map<String, String> DISPLAY_SOURCES = Map.of(
        "depot_source_combine_item_names", "item_names",
        "content_observer_source_count_items", "count_items"
    );

    private final int version;

    private StructureUpdater(int version) {
        this.version = version;
    }

    /**
     * @param structure the structure, which may be changed
     * @param version   the version of Minecraft that saved it
     */
    public static CompoundTag update(CompoundTag structure, int version) {
        structure = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), structure, version);
        if (version <= LAST_NEOFORGE_VERSION) {
            StructureUpdater updater = new StructureUpdater(version);
            updateComponents(structure.getListOrEmpty("blocks"));
            updateComponents(structure.getListOrEmpty("entities"));
            for (Tag block : structure.getListOrEmpty("blocks")) {
                ((CompoundTag) block).getCompound("nbt").ifPresent(updater::updateBlockEntity);
            }
            for (Tag entity : structure.getListOrEmpty("entities")) {
                ((CompoundTag) entity).getCompound("nbt").ifPresent(StructureUpdater::updateEntity);
            }
        }
        return NbtUtils.addCurrentDataVersion(structure);
    }

    private static void updateEntity(CompoundTag nbt) {
        if (nbt.getStringOr("id", "").equals("create:super_glue") && nbt.contains("From")) {
            ListTag box = new ListTag();
            box.addAll(nbt.getListOrEmpty("From"));
            box.addAll(nbt.getListOrEmpty("To"));
            nbt.put("Box", box);
            nbt.remove("From");
            nbt.remove("To");
        }
    }

    private void updateBlockEntity(CompoundTag nbt) {
        String id = nbt.getStringOr("id", "");
        if (!id.startsWith("create:")) {
            return;
        }
        updateValues(nbt);
        switch (id) {
            case "create:fluid_tank", "create:creative_fluid_tank" ->
                replace(nbt, "TankContent", "Fluid", fluid(nbt.getCompoundOrEmpty("TankContent")));
            case "create:hose_pulley" -> replace(nbt, "Tank", "Fluid", fluid(nbt.getCompoundOrEmpty("Tank")));
            case "create:depot", "create:weighted_ejector", "create:track_station" ->
                replace(nbt, "OutputBuffer", "Inventory", items(nbt, "OutputBuffer"));
            case "create:item_vault" -> nbt.put("Inventory", items(nbt, "Inventory"));
            case "create:schematicannon" -> {
                nbt.put("Inventory", slots(nbt, "Inventory"));
                CompoundTag options = nbt.getCompoundOrEmpty("Options");
                // Saved like this before 1.21
                if (options.contains("ReplaceMode")) {
                    CompoundTag updated = new CompoundTag();
                    updated.putInt("replace_mode", options.getIntOr("ReplaceMode", 0));
                    updated.putBoolean("skip_missing", options.getBooleanOr("SkipMissing", false));
                    updated.putBoolean("replace_block_entities", options.getBooleanOr("ReplaceTileEntities", false));
                    nbt.put("Options", updated);
                }
            }
            case "create:schematic_table" -> nbt.put("Inventory", slots(nbt, "Inventory"));
            case "create:stock_ticker" -> {
                replace(nbt, "ReceivedPayments", "Inventory", items(nbt, "ReceivedPayments"));
                CompoundTag hidden = new CompoundTag();
                for (Tag entry : nbt.getListOrEmpty("HiddenCategories")) {
                    CompoundTag player = (CompoundTag) entry;
                    ListTag indices = new ListTag();
                    for (int index : player.getIntArray("Indices").orElse(new int[0])) {
                        indices.add(IntTag.valueOf(index));
                    }
                    player.read("Id", UUIDUtil.CODEC).ifPresent(uuid -> hidden.put(uuid.toString(), indices));
                }
                nbt.put("HiddenCategories", hidden);
            }
            case "create:redstone_link" -> nbt.getLong("LastKnownPosition")
                .ifPresent(pos -> nbt.store("LastKnownPosition", BlockPos.CODEC, BlockPos.of(pos)));
            case "create:redstone_requester" -> {
                // Saved like this before 1.21, and not read anymore
                if (nbt.getCompoundOrEmpty("EncodedRequest").contains("Entries")) {
                    nbt.remove("EncodedRequest");
                }
            }
            case "create:track" -> {
                for (Tag entry : nbt.getListOrEmpty("Connections")) {
                    CompoundTag connection = (CompoundTag) entry;
                    for (String key : List.of("Positions", "Starts", "Axes", "Normals", "Smoothing")) {
                        if (connection.contains(key)) {
                            connection.put(key, pair(connection.getListOrEmpty(key)));
                        }
                    }
                }
            }
            case "create:package_frogport", "create:package_postbox" ->
                nbt.put("Inventory", nbt.getCompoundOrEmpty("Inventory").getListOrEmpty("Items"));
            case "create:toolbox" -> {
                CompoundTag inventory = nbt.getCompoundOrEmpty("Inventory");
                CompoundTag stacks = new CompoundTag();
                for (Tag item : inventory.getListOrEmpty("Items")) {
                    CompoundTag stack = (CompoundTag) item;
                    String slot = String.valueOf(stack.getIntOr("Slot", 0));
                    stack.remove("Slot");
                    stacks.put(slot, stack);
                }
                CompoundTag items = new CompoundTag();
                items.put("items", stacks);
                items.putInt("size", inventory.getIntOr("Size", 0));
                inventory.put("Items", items);
                inventory.remove("Size");
            }
            case "create:chain_conveyor" -> {
                ListTag targets = new ListTag();
                ListTag packages = new ListTag();
                for (Tag entry : nbt.getListOrEmpty("TravellingPackages")) {
                    CompoundTag travelling = (CompoundTag) entry;
                    targets.add(travelling.get("Target"));
                    packages.add(travelling.getListOrEmpty("Packages"));
                }
                CompoundTag travelling = new CompoundTag();
                travelling.put("Keys", targets);
                travelling.put("Values", packages);
                nbt.put("TravellingPackages", travelling);
            }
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
                nbt.put("Inventory", slots(nbt, "Inventory"));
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
            case "create:flap_display" -> {
                for (String key : List.copyOf(nbt.keySet())) {
                    if (key.startsWith("Dye")) {
                        nbt.putString(key, nbt.getStringOr(key, "").toLowerCase(Locale.ROOT));
                    }
                }
            }
            case "create:mechanical_arm" ->
                nbt.getString("Phase").ifPresent(phase -> nbt.putString("Phase", phase.toLowerCase(Locale.ROOT)));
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
            case "create:table_cloth" -> {
                Direction facing = Direction.from2DDataValue(nbt.getIntOr("Facing", 0));
                nbt.putString("Facing", facing.getSerializedName());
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
        for (Direction side : Direction.values()) {
            nbt.getCompound(side.getSerializedName()).flatMap(pipe -> pipe.getCompound("Flow")).ifPresent(flow -> {
                CompoundTag fluid = fluid(flow);
                flow.remove("FluidName");
                flow.remove("Amount");
                replace(flow, "Fluid", "Fluid", fluid);
            });
        }
    }

    private void updateValues(CompoundTag nbt) {
        for (String key : List.copyOf(nbt.keySet())) {
            Tag value = nbt.get(key);
            if (DROPPED.contains(key)) {
                nbt.remove(key);
            } else if (ITEMS.contains(key) && value instanceof CompoundTag item && !item.contains("Item")) {
                if (item.isEmpty() || item.getStringOr("id", "").equals("minecraft:air")) {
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
            } else if (GAUGES.contains(key) && value instanceof ListTag gauges) {
                ListTag positions = new ListTag();
                gauges.forEach(gauge -> positions.add(gaugePosition((CompoundTag) gauge)));
                nbt.put(key, positions);
            } else if (GAUGE_CONNECTIONS.contains(key) && value instanceof ListTag gauges) {
                ListTag connections = new ListTag();
                gauges.forEach(gauge -> connections.add(gaugeConnection((CompoundTag) gauge)));
                nbt.put(key, connections);
            } else if (TEXTS.contains(key) && value instanceof StringTag) {
                nbt.put(key, fix(References.TEXT_COMPONENT, value));
            } else if (DIRECTIONS.contains(key) && value instanceof NumericTag number) {
                nbt.putString(key, Direction.from3DDataValue(number.intValue()).getSerializedName());
            } else if (DIRECTION_LISTS.contains(key) && value instanceof CollectionTag directions) {
                ListTag names = new ListTag();
                for (Tag direction : directions) {
                    int side = ((NumericTag) direction).intValue();
                    names.add(StringTag.valueOf(Direction.from3DDataValue(side).getSerializedName()));
                }
                nbt.put(key, names);
            } else if ((ENUMS.contains(key) || DIRECTIONS.contains(key)) && value instanceof StringTag(String name)) {
                nbt.putString(key, name.toLowerCase(Locale.ROOT));
            } else {
                nbt.put(key, updateNested(value));
            }
        }
    }

    private Tag updateNested(Tag value) {
        if (value instanceof CompoundTag compound) {
            if (compound.keySet().equals(Set.of("X", "Y", "Z"))) {
                return new IntArrayTag(new int[]{
                    compound.getIntOr("X", 0),
                    compound.getIntOr("Y", 0),
                    compound.getIntOr("Z", 0)
                });
            }
            if (compound.contains("Name") && Set.of("Name", "Properties").containsAll(compound.keySet())) {
                return fix(References.BLOCK_STATE, compound);
            }
            updateValues(compound);
        } else if (value instanceof ListTag list) {
            ListTag updated = new ListTag();
            for (Tag element : list) {
                updated.add(updateNested(element));
            }
            return updated;
        }
        return value;
    }

    private static CompoundTag gaugePosition(CompoundTag gauge) {
        if (!gauge.contains("Slot")) {
            return gauge;
        }
        // Saved like this before 1.21
        CompoundTag position = new CompoundTag();
        position.store("pos", BlockPos.CODEC, new BlockPos(
            gauge.getIntOr("X", 0),
            gauge.getIntOr("Y", 0),
            gauge.getIntOr("Z", 0)
        ));
        position.store("slot", PanelSlot.CODEC, PanelSlot.values()[gauge.getIntOr("Slot", 0)]);
        return position;
    }

    private static CompoundTag gaugeConnection(CompoundTag gauge) {
        if (!gauge.contains("Slot")) {
            return gauge;
        }
        CompoundTag connection = new CompoundTag();
        connection.put("position", gaugePosition(gauge));
        connection.putInt("amount", gauge.getIntOr("Amount", 0));
        connection.putInt("arrow_bending", gauge.getIntOr("ArrowBending", 0));
        return connection;
    }

    /**
     * Unwraps two values that are each in a compound of their own.
     */
    private static ListTag pair(ListTag wrapped) {
        ListTag pair = new ListTag();
        for (Tag tag : wrapped) {
            pair.add(tag instanceof CompoundTag compound && compound.size() == 1 ? compound.values().iterator().next() : tag);
        }
        return pair;
    }

    private static boolean isItemList(Tag value) {
        return value instanceof ListTag list && list.stream()
            .allMatch(element -> element instanceof CompoundTag item && (item.isEmpty() || item.contains("id")));
    }

    private Tag item(CompoundTag item) {
        if (item.getStringOr("id", "").equals("minecraft:air")) {
            return new CompoundTag();
        }
        if (item.isEmpty()) {
            return item;
        }
        if (version >= COMPONENTS_VERSION) {
            if (!item.contains("count")) {
                item.putInt("count", item.getIntOr("Count", 1));
            }
            item.remove("Count");
            item.remove("tag");
        }
        return fix(References.ITEM_STACK, item);
    }

    /**
     * Updates Create's components of every item in a tag, those in vanilla containers and in other items too.
     */
    private static void updateComponents(Tag value) {
        if (value instanceof ListTag list) {
            list.forEach(StructureUpdater::updateComponents);
        } else if (value instanceof CompoundTag compound) {
            compound.values().forEach(StructureUpdater::updateComponents);
            compound.getCompound("components").ifPresent(components -> {
                // The port saves item tags with their #
                for (Tag entry : components.getListOrEmpty("create:attribute_filter_matched_attributes")) {
                    CompoundTag attribute = ((CompoundTag) entry).getCompoundOrEmpty("attribute");
                    if (attribute.getStringOr("type", "").equals("create:in_tag")) {
                        attribute.putString("value", "#" + attribute.getStringOr("value", ""));
                    }
                }
                for (Tag entry : components.getCompoundOrEmpty("create:train_schedule").getListOrEmpty("Entries")) {
                    ((CompoundTag) entry).getList("Conditions").ifPresent(conditions -> {
                        ListTag columns = new ListTag();
                        for (Tag conditionList : conditions) {
                            CompoundTag column = new CompoundTag();
                            column.put("Column", conditionList);
                            columns.add(column);
                        }
                        ((CompoundTag) entry).put("Conditions", columns);
                    });
                }
            });
        }
    }

    private Tag fix(TypeReference type, Tag value) {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        return DataFixers.getDataFixer()
            .update(type, new Dynamic<>(NbtOps.INSTANCE, value), version, current)
            .getValue();
    }

    private static CompoundTag fluid(CompoundTag tank) {
        CompoundTag fluid = tank.getCompoundOrEmpty("Fluid");
        if (tank.contains("FluidName")) {
            // Saved like this before 1.21
            fluid = new CompoundTag();
            fluid.putString("id", tank.getStringOr("FluidName", ""));
            fluid.putInt("amount", tank.getIntOr("Amount", 0));
            if (fluid.getStringOr("id", "").equals("minecraft:empty") || fluid.getIntOr("amount", 0) == 0) {
                return new CompoundTag();
            }
        }
        if (fluid.contains("amount")) {
            fluid.putInt("amount", fluid.getIntOr("amount", 0) * MILLIBUCKETS_TO_DROPLETS);
        }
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

    /**
     * Like {@link #items}, with every item at the index of its slot.
     */
    private static ListTag slots(CompoundTag nbt, String key) {
        ListTag slots = new ListTag();
        for (Tag item : nbt.getCompoundOrEmpty(key).getListOrEmpty("Items")) {
            CompoundTag stack = (CompoundTag) item;
            int slot = stack.getIntOr("Slot", 0);
            stack.remove("Slot");
            while (slots.size() <= slot) {
                slots.add(new CompoundTag());
            }
            slots.set(slot, stack);
        }
        return slots;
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
