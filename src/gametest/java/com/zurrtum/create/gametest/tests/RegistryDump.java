package com.zurrtum.create.gametest.tests;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltShapes;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * With {@code -Dcreate-onward.dumpRegistries=<file>}, writes what vanilla and the mod register to a JSON file. Without it, passes and does nothing.
 */
public class RegistryDump extends CreateGameTests {
	private static final EmptyBlockGetter EMPTY = EmptyBlockGetter.INSTANCE;
	private final Map<String, Integer> shapes = new LinkedHashMap<>();
	private final JsonArray shapeList = new JsonArray();
	private RegistryOps<Tag> ops;
	private Map<String, Entity> askers;

	@GameTest
	public void registryDump(CreateGameTestHelper helper) throws IOException, ReflectiveOperationException {
		String target = System.getProperty("create-onward.dumpRegistries");
		if (target == null) {
			helper.succeed();
			return;
		}
		ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		askers = askers(helper);
		JsonObject root = new JsonObject();
		root.add("registries", registries());
		root.add("blocks", blocks(helper));
		root.add("items", items());
		root.add("entity_types", entityTypes(helper));
		root.add("block_entity_types", blockEntityTypes());
		root.add("fluids", fluids());
		root.add("shapes", shapeList);
		Gson gson = new GsonBuilder().disableHtmlEscaping().create();
		Files.writeString(Path.of(target), gson.toJson(root));
		helper.succeed();
	}

	/** Every registry with an entry that isn't vanilla's, with its vanilla size and those entries' raw IDs. */
	private static JsonObject registries() {
		JsonObject out = new JsonObject();
		for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
			add(out, registry);
		}
		return out;
	}

	private static <T> void add(JsonObject out, Registry<T> registry) {
		JsonObject entries = new JsonObject();
		int vanilla = 0;
		for (T entry : registry) {
			Identifier id = registry.getKey(entry);
			if (id == null || id.getNamespace().equals("minecraft") || id.getNamespace().equals("brigadier")) {
				vanilla++;
			} else {
				entries.addProperty(id.toString(), registry.getId(entry));
			}
		}
		if (!entries.isEmpty()) {
			JsonObject registryOut = new JsonObject();
			registryOut.addProperty("vanilla", vanilla);
			registryOut.add("entries", entries);
			out.add(registry.key().identifier().toString(), registryOut);
		}
	}

	/** Vanilla's and the mod's, without what the test mods add. */
	private static boolean listed(Identifier id) {
		return id.getNamespace().equals("create") || id.getNamespace().equals("minecraft");
	}

	private JsonArray blocks(CreateGameTestHelper helper) {
		JsonArray out = new JsonArray();
		for (Block block : BuiltInRegistries.BLOCK) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			if (!listed(id)) {
				continue;
			}
			JsonObject json = new JsonObject();
			json.addProperty("id", id.toString());
			json.addProperty("class", className(block));
			BlockState first = block.getStateDefinition().getPossibleStates().getFirst();
			BlockState def = block.defaultBlockState();
			json.addProperty("first", Block.getId(first));
			json.addProperty("default", Block.getId(def) - Block.getId(first));
			JsonArray properties = new JsonArray();
			for (Property<?> property : block.getStateDefinition().getProperties()) {
				JsonArray entry = new JsonArray();
				entry.add(property.getName());
				entry.add(values(property));
				properties.add(entry);
			}
			json.add("properties", properties);
			json.addProperty("hardness", def.getDestroySpeed(EMPTY, BlockPos.ZERO));
			json.addProperty("resistance", block.getExplosionResistance());
			json.addProperty("sound", def.getSounds().map(key -> key.identifier().toString()).orElse(""));
			json.addProperty("friction", block.getFriction());
			json.addProperty("speed", block.getSpeedFactor());
			json.addProperty("jump", block.getJumpFactor());
			json.addProperty("bounce", block.getBounceRestitution());
			json.addProperty("fall_reduction", block.getFallDistanceReduction());
			json.addProperty("dynamic", block.hasDynamicShape());
			json.addProperty("tool", def.requiresCorrectToolForDrops());
			json.addProperty("loot", block.getLootTable().map(key -> key.identifier().toString()).orElse(""));
			json.addProperty("item", BuiltInRegistries.ITEM.getKey(block.asItem()).toString());
			json.addProperty("block_entity", blockEntity(block, def));
			json.add("overrides", overrides(block.getClass()));
			JsonArray states = new JsonArray();
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				JsonObject entry = state(state);
				entry.addProperty("bare", block instanceof EntityBlock && blockEntity(block, state).isEmpty());
				entry.addProperty("picked", picked(helper, state));
				states.add(entry);
			}
			json.add("states", states);
			json.add("turned", others(block, state -> state.rotate(Rotation.CLOCKWISE_90)));
			json.add("turned_twice", others(block, state -> state.rotate(Rotation.CLOCKWISE_180)));
			json.add("turned_back", others(block, state -> state.rotate(Rotation.COUNTERCLOCKWISE_90)));
			json.add("left_right", others(block, state -> state.mirror(Mirror.LEFT_RIGHT)));
			json.add("front_back", others(block, state -> state.mirror(Mirror.FRONT_BACK)));
			out.add(json);
		}
		return out;
	}

	/** What each of a block's states becomes, by its place among them. */
	private static JsonArray others(Block block, UnaryOperator<BlockState> change) {
		int first = Block.getId(block.getStateDefinition().getPossibleStates().getFirst());
		JsonArray out = new JsonArray();
		for (BlockState state : block.getStateDefinition().getPossibleStates()) {
			out.add(Block.getId(change.apply(state)) - first);
		}
		return out;
	}

	/** The methods of vanilla's that the mod's own classes have, and the mod's interfaces. */
	private static JsonArray overrides(Class<?> type) {
		Set<String> vanilla = new HashSet<>();
		Set<String> names = new TreeSet<>();
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			if (!c.getName().startsWith("com.zurrtum.")) {
				for (Method method : c.getDeclaredMethods()) {
					vanilla.add(method.getName());
				}
			}
		}
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			if (c.getName().startsWith("com.zurrtum.")) {
				for (Method method : c.getDeclaredMethods()) {
					if (!method.isSynthetic() && vanilla.contains(method.getName())) {
						names.add(method.getName());
					}
				}
			}
			interfaces(c, names);
		}
		JsonArray out = new JsonArray();
		names.forEach(out::add);
		return out;
	}

	private static void interfaces(Class<?> type, Set<String> names) {
		for (Class<?> c : type.getInterfaces()) {
			if (c.getName().startsWith("com.zurrtum.")) {
				names.add(c.getSimpleName());
			}
			interfaces(c, names);
		}
	}

	private static String picked(CreateGameTestHelper helper, BlockState state) {
		try {
			ItemStack stack = state.getCloneItemStack(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), false);
			return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		} catch (RuntimeException e) {
			return "";
		}
	}

	/** The sides redstone wire connects from, a bit for each direction from the wire to the block, and 64 for wire higher or lower. */
	private static int wire(BlockState state) {
		int out = state.shouldRedstoneWireConnectTo(EMPTY, BlockPos.ZERO, null) ? 64 : 0;
		for (Direction direction : Direction.values()) {
			if (state.shouldRedstoneWireConnectTo(EMPTY, BlockPos.ZERO, direction)) {
				out |= 1 << direction.get3DDataValue();
			}
		}
		return out;
	}

	private static <T extends Comparable<T>> JsonArray values(Property<T> property) {
		JsonArray out = new JsonArray();
		for (T value : property.getPossibleValues()) {
			out.add(property.getName(value));
		}
		return out;
	}

	private static String blockEntity(Block block, BlockState state) {
		if (!(block instanceof EntityBlock entityBlock) || !state.hasBlockEntity()) {
			return "";
		}
		BlockEntity entity = entityBlock.newBlockEntity(BlockPos.ZERO, state);
		return entity == null ? "" : String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()));
	}

	private JsonObject state(BlockState state) {
		JsonObject json = new JsonObject();
		json.addProperty("light", state.getLightEmission());
		json.addProperty("dampening", state.getLightDampening());
		json.addProperty("collision", shape(() -> state.getCollisionShape(EMPTY, BlockPos.ZERO)));
		askers.forEach((name, entity) -> json.addProperty("collision_" + name, shape(() -> collision(state, entity))));
		json.addProperty("outline", shape(() -> state.getShape(EMPTY, BlockPos.ZERO)));
		json.addProperty("occlusion", shape(state::getOcclusionShape));
		json.addProperty("support", shape(() -> state.getBlockSupportShape(EMPTY, BlockPos.ZERO)));
		json.addProperty("interaction", shape(() -> state.getInteractionShape(EMPTY, BlockPos.ZERO)));
		int sturdy = 0;
		for (Direction direction : Direction.values()) {
			if (test(() -> state.isFaceSturdy(EMPTY, BlockPos.ZERO, direction, SupportType.FULL))) {
				sturdy |= 1 << direction.get3DDataValue();
			}
		}
		json.addProperty("sturdy", sturdy);
		json.addProperty("push", state.getPistonPushReaction().name().toLowerCase());
		json.addProperty("map_color", number(() -> state.getMapColor(EMPTY, BlockPos.ZERO).id));
		json.addProperty("fluid", state.getFluidState().isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(state.getFluidState().getType()).toString());
		json.addProperty("instrument", state.instrument().getSerializedName());
		json.addProperty("wire", number(() -> wire(state)));
		StringBuilder flags = new StringBuilder();
		flag(flags, "conductor", () -> state.isRedstoneConductor(EMPTY, BlockPos.ZERO));
		flag(flags, "suffocating", () -> state.isSuffocating(EMPTY, BlockPos.ZERO));
		flag(flags, "signal", state::isSignalSource);
		flag(flags, "analog", state::hasAnalogOutputSignal);
		flag(flags, "solid", state::isSolid);
		flag(flags, "solid_render", state::isSolidRender);
		flag(flags, "occludes", state::canOcclude);
		flag(flags, "shape_occludes", state::useShapeForLightOcclusion);
		flag(flags, "skylight", state::propagatesSkylightDown);
		flag(flags, "air", state::isAir);
		flag(flags, "replaceable", state::canBeReplaced);
		flag(flags, "random_ticks", state::isRandomlyTicking);
		flag(flags, "burns", state::ignitedByLava);
		flag(flags, "full_collision", () -> state.isCollisionShapeFullBlock(EMPTY, BlockPos.ZERO));
		flag(flags, "pathfindable", () -> state.isPathfindable(PathComputationType.LAND));
		json.addProperty("flags", flags.toString());
		return json;
	}

	/** A belt asks its controller who rides it. A player's client keeps the lower shape until they do, so theirs is that one. */
	private static VoxelShape collision(BlockState state, Entity entity) {
		if (entity instanceof Player && state.getBlock() instanceof BeltBlock) {
			return BeltShapes.getCollisionShape(state);
		}
		return state.getCollisionShape(EMPTY, BlockPos.ZERO, CollisionContext.of(entity));
	}

	/** One of each kind that some block's collision differs for, above the block. */
	private static Map<String, Entity> askers(CreateGameTestHelper helper) {
		Map<String, Entity> out = new LinkedHashMap<>();
		out.put("mob", EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.COMMAND));
		out.put("player", helper.makeMockPlayer(GameType.SURVIVAL));
		out.put("item", EntityTypes.ITEM.create(helper.getLevel(), EntitySpawnReason.COMMAND));
		out.put("minecart", EntityTypes.MINECART.create(helper.getLevel(), EntitySpawnReason.COMMAND));
		out.values().forEach(entity -> entity.setPos(0.5, 2, 0.5));
		return out;
	}

	private static void flag(StringBuilder flags, String name, Supplier<Boolean> value) {
		if (test(value)) {
			flags.append(flags.isEmpty() ? "" : " ").append(name);
		}
	}

	/** Some blocks need a real world for a value, which then is worked out by the block's own code. */
	private static boolean test(Supplier<Boolean> value) {
		try {
			return value.get();
		} catch (RuntimeException e) {
			return false;
		}
	}

	private static int number(Supplier<Integer> value) {
		try {
			return value.get();
		} catch (RuntimeException e) {
			return -1;
		}
	}

	private int shape(Supplier<VoxelShape> supplier) {
		VoxelShape shape;
		try {
			shape = supplier.get();
		} catch (RuntimeException e) {
			return -1;
		}
		JsonArray boxes = new JsonArray();
		for (AABB box : shape.toAabbs()) {
			JsonArray corners = new JsonArray();
			for (double corner : new double[]{box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ}) {
				corners.add(corner * 16);
			}
			boxes.add(corners);
		}
		return shapes.computeIfAbsent(boxes.toString(), key -> {
			shapeList.add(boxes);
			return shapeList.size() - 1;
		});
	}

	private JsonArray items() {
		JsonArray out = new JsonArray();
		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			if (!listed(id)) {
				continue;
			}
			JsonObject json = new JsonObject();
			json.addProperty("id", id.toString());
			json.addProperty("class", className(item));
			json.addProperty("max_stack", item.getDefaultMaxStackSize());
			json.addProperty("block", item instanceof BlockItem blockItem ? BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()).toString() : "");
			ItemStackTemplate remainder = item.getCraftingRemainder();
			json.addProperty("remainder", remainder == null ? "" : BuiltInRegistries.ITEM.getKey(remainder.item().value()).toString());
			json.addProperty("fits_in_containers", item.canFitInsideContainerItems());
			json.add("overrides", overrides(item.getClass()));
			json.addProperty("use_duration", number(() -> item.getUseDuration(item.getDefaultInstance(), null)));
			json.addProperty("components", components(item.components()));
			out.add(json);
		}
		return out;
	}

	/** The components an item has on top of, or in place of, the ones every item has. */
	private String components(DataComponentMap components) {
		CompoundTag out = new CompoundTag();
		for (TypedDataComponent<?> component : components) {
			if (component.type().isTransient() || component.value().equals(DataComponents.COMMON_ITEM_COMPONENTS.get(component.type()))) {
				continue;
			}
			String key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type()).toString();
			out.put(key, component.encodeValue(ops).getOrThrow());
		}
		return out.toString();
	}

	/** The entity's synced data by index: each slot's serializer, the name of the constant for it, and its value at first. */
	private static JsonArray synchedData(Entity entity) throws ReflectiveOperationException {
		Map<EntityDataAccessor<?>, String> names = new HashMap<>();
		for (Class<?> type = entity.getClass(); type != Object.class; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers()) && field.getType() == EntityDataAccessor.class) {
					field.setAccessible(true);
					names.put((EntityDataAccessor<?>) field.get(null), field.getName().toLowerCase(Locale.ROOT));
				}
			}
		}
		Field items = SynchedEntityData.class.getDeclaredField("itemsById");
		items.setAccessible(true);
		JsonArray out = new JsonArray();
		for (SynchedEntityData.DataItem<?> item : (SynchedEntityData.DataItem<?>[]) items.get(entity.getEntityData())) {
			JsonObject slot = new JsonObject();
			slot.addProperty("index", item.getAccessor().id());
			slot.addProperty("serializer", EntityDataSerializers.getSerializedId(item.getAccessor().serializer()));
			slot.addProperty("name", names.getOrDefault(item.getAccessor(), ""));
			slot.addProperty("value", String.valueOf(item.getValue()));
			out.add(slot);
		}
		return out;
	}

	private static JsonArray entityTypes(CreateGameTestHelper helper) throws ReflectiveOperationException {
		JsonArray out = new JsonArray();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			if (!listed(id)) {
				continue;
			}
			JsonObject json = new JsonObject();
			json.addProperty("id", id.toString());
			json.addProperty("width", type.getWidth());
			json.addProperty("height", type.getHeight());
			json.addProperty("eye_height", type.getDimensions().eyeHeight());
			json.addProperty("category", type.getCategory().getSerializedName());
			json.addProperty("tracking_range", type.clientTrackingRange());
			json.addProperty("update_interval", type.updateInterval());
			json.addProperty("track_deltas", type.trackDeltas());
			json.addProperty("fire_immune", type.fireImmune());
			json.addProperty("summonable", type.canSummon());
			json.addProperty("saved", type.canSerialize());
			Entity entity = type == EntityTypes.PLAYER ? helper.makeMockPlayer(GameType.SURVIVAL) :
				type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
			json.addProperty("class", entity == null ? "" : className(entity));
			if (entity != null) {
				json.add("data", synchedData(entity));
			}
			out.add(json);
		}
		return out;
	}

	private static JsonArray blockEntityTypes() {
		JsonArray out = new JsonArray();
		for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
			Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
			if (!listed(id)) {
				continue;
			}
			JsonObject json = new JsonObject();
			json.addProperty("id", id.toString());
			JsonArray blocks = new JsonArray();
			String className = "";
			for (Block block : BuiltInRegistries.BLOCK) {
				if (!type.isValid(block.defaultBlockState())) {
					continue;
				}
				blocks.add(BuiltInRegistries.BLOCK.getKey(block).toString());
				if (className.isEmpty() && block instanceof EntityBlock) {
					BlockEntity entity = type.create(BlockPos.ZERO, block.defaultBlockState());
					className = entity == null ? "" : className(entity);
				}
			}
			json.add("blocks", blocks);
			json.addProperty("class", className);
			out.add(json);
		}
		return out;
	}

	private static JsonArray fluids() {
		JsonArray out = new JsonArray();
		for (Fluid fluid : BuiltInRegistries.FLUID) {
			Identifier id = BuiltInRegistries.FLUID.getKey(fluid);
			if (!listed(id)) {
				continue;
			}
			JsonObject json = new JsonObject();
			json.addProperty("id", id.toString());
			json.addProperty("class", className(fluid));
			json.addProperty("bucket", fluid.getBucket().identifier().toString());
			json.addProperty("block", BuiltInRegistries.BLOCK.getKey(fluid.defaultFluidState().createLegacyBlock().getBlock()).toString());
			json.addProperty("source", fluid.isSource(fluid.defaultFluidState()));
			out.add(json);
		}
		return out;
	}

	private static String className(Object object) {
		return object.getClass().getName().replace("com.zurrtum.create.", "").replace("net.minecraft.", "mc.");
	}
}
