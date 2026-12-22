package com.zurrtum.create.client.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.content.contraptions.actors.trainControls.ControlsHandler;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.actors.seat.SeatBlock;
import com.zurrtum.create.content.contraptions.actors.seat.SeatEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.contraptions.mounted.CartAssembleRailType;
import com.zurrtum.create.content.contraptions.mounted.CartAssemblerBlock;
import com.zurrtum.create.content.equipment.blueprint.BlueprintEntity;
import com.zurrtum.create.content.equipment.potatoCannon.PotatoProjectileEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.gametest.TrainLine;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks that every kind of entity reaches the client, stays where the server has it and can be used.
 */
public class TestEntities extends ClientTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		this.context = context;
		this.world = world;
		world.getServer().runCommand("gamemode creative @a");
		blueprints();
		packagesAndGlue();
		seat();
		potatoCannon();
		pulley();
		minecart();
		train();
	}

	private void blueprints() {
		onServer((level, player) -> {
			for (int x = -4; x <= 4; x++) {
				for (int y = 0; y <= 4; y++) {
					level.setBlockAndUpdate(new BlockPos(x, FLOOR + y, 5), Blocks.STONE.defaultBlockState());
				}
				for (int z = 1; z < 5; z++) {
					level.setBlockAndUpdate(new BlockPos(x, FLOOR + 4, z), Blocks.STONE.defaultBlockState());
				}
			}
			level.addFreshEntity(new BlueprintEntity(level, new BlockPos(0, FLOOR + 1, 4), Direction.NORTH, Direction.DOWN));
			level.addFreshEntity(new BlueprintEntity(level, new BlockPos(3, FLOOR, 2), Direction.UP, Direction.SOUTH));
			level.addFreshEntity(new BlueprintEntity(level, new BlockPos(-3, FLOOR + 3, 2), Direction.DOWN, Direction.SOUTH));
		});
		moveTo(world, 0.5, FLOOR, -1.5, 0, 0);
		context.waitTicks(10);
		compare("blueprints", BlueprintEntity.class, 3);
		context.takeScreenshot("entity-blueprints");
		onServer((level, player) -> all(level, BlueprintEntity.class).forEach(Entity::discard));
		clear();
	}

	private void packagesAndGlue() {
		onServer((level, player) -> {
			for (int i = 0; i < 3; i++) {
				ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.STICK, 5)));
				level.addFreshEntity(PackageEntity.fromItemStack(level, new Vec3(i * 2 - 1.5, FLOOR + 3, 3.5), box));
			}
			level.addFreshEntity(new SuperGlueEntity(level, new AABB(-2, FLOOR, 5, 1, FLOOR + 2, 7)));
			player.getInventory().setSelectedItem(new ItemStack(AllItems.SUPER_GLUE));
		});
		context.waitTicks(40);
		compare("packages", PackageEntity.class, 3);
		compare("glue", SuperGlueEntity.class, 1);
		context.takeScreenshot("entity-packages");
		onServer((level, player) -> {
			all(level, PackageEntity.class).forEach(Entity::discard);
			all(level, SuperGlueEntity.class).forEach(Entity::discard);
			player.getInventory().clearContent();
		});
	}

	private void seat() {
		BlockPos pos = floor(0, 2);
		onServer((level, player) -> level.setBlockAndUpdate(pos, AllBlocks.SEAT.pick(DyeColor.RED).defaultBlockState()));
		context.waitTicks(5);
		context.getInput().lookAt(pos);
		context.waitTick();
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.player.getVehicle() instanceof SeatEntity), "seat: a click doesn't sit down");
		context.takeScreenshot("entity-seat");
		context.getInput().holdKeyFor(options -> options.keyShift, 5);
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.player.getVehicle() == null), "seat: can't stand up");
		onServer((level, player) -> check(all(level, SeatEntity.class).isEmpty(), "seat: the entity stays behind"));
		onServer((level, player) -> SeatBlock.sitDown(level, pos, player));
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.player.getVehicle() instanceof SeatEntity), "seat: the server can't seat a player");
		onServer((level, player) -> player.stopRiding());
		clear();
	}

	private void potatoCannon() {
		moveTo(world, 0.5, FLOOR, 0.5, 0, -20);
		onServer((level, player) -> {
			player.getInventory().setSelectedItem(new ItemStack(AllItems.POTATO_CANNON));
			player.getInventory().add(new ItemStack(Items.POTATO, 16));
		});
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
		compare("potato cannon", PotatoProjectileEntity.class, 1);
		context.takeScreenshot("entity-potato");
		onServer((level, player) -> player.getInventory().clearContent());
		context.waitTicks(60);
	}

	/** The client moves this one by itself. Positions sent by the server must not pull it back. */
	private void pulley() {
		moveTo(world, 0.5, FLOOR, -4.5, 0, -20);
		onServer((level, player) -> {
			BlockPos pulley = new BlockPos(0, FLOOR + 8, 4);
			level.setBlockAndUpdate(pulley.below(), Blocks.OAK_PLANKS.defaultBlockState());
			level.setBlockAndUpdate(pulley, AllBlocks.ROPE_PULLEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.X));
			level.setBlockAndUpdate(
				pulley.west(),
				AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST)
			);
		});
		context.waitTicks(20);
		double last = Double.NaN;
		for (int tick = 0; tick < 100; tick++) {
			double y = context.computeOnClient(client -> {
				for (Entity entity : client.level.entitiesForRendering()) {
					if (entity instanceof AbstractContraptionEntity) {
						return entity.getY();
					}
				}
				return Double.NaN;
			});
			if (y > last + 0.001) {
				problem("pulley: jumped up from " + last + " to " + y + " in tick " + tick);
			}
			last = y;
			if (tick == 50) {
				context.takeScreenshot("entity-pulley");
			}
			context.waitTick();
		}
		check(last < FLOOR + 6, "pulley: it stands still at " + last);
		compare("pulley", AbstractContraptionEntity.class, 1);
		ride();
		onServer((level, player) -> level.setBlockAndUpdate(new BlockPos(0, FLOOR + 8, 4), Blocks.AIR.defaultBlockState()));
		clear();
	}

	/** Stands on the block while it is pulled up. */
	private void ride() {
		context.waitTicks(200);
		moveTo(world, 0.5, FLOOR + 1.1, 4.5, 0, 0);
		context.waitTicks(10);
		onServer((level, player) -> ((CreativeMotorBlockEntity) level.getBlockEntity(new BlockPos(-1, FLOOR + 8, 4))).generatedSpeed.setValue(-32));
		context.waitTicks(60);
		Vec3 client = playerPosition();
		check(client.y > FLOOR + 2.5, "pulley: it doesn't lift the player, who is at " + client);
		onServer((level, player) -> check(
			player.position().distanceTo(client) < 0.6,
			"pulley: the server has the lifted player at " + player.position() + " instead of " + client
		));
		context.takeScreenshot("entity-pulley-ride");
	}

	private void minecart() {
		moveTo(world, 0.5, FLOOR, -2.5, 0, 20);
		onServer((level, player) -> {
			for (int x = -6; x <= 6; x++) {
				level.setBlockAndUpdate(floor(x, 2), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
			}
			level.setBlockAndUpdate(floor(0, 2).below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			level.setBlockAndUpdate(floor(0, 2), AllBlocks.CART_ASSEMBLER.defaultBlockState()
				.setValue(CartAssemblerBlock.RAIL_SHAPE, RailShape.EAST_WEST)
				.setValue(CartAssemblerBlock.RAIL_TYPE, CartAssembleRailType.REGULAR)
				.setValue(CartAssemblerBlock.POWERED, true));
			level.setBlockAndUpdate(floor(0, 2).above(), Blocks.OAK_PLANKS.defaultBlockState());
		});
		world.getServer().runCommand("summon minecraft:minecart 0.5 %s 2.5 {Motion:[0.05,0.0,0.0]}".formatted(FLOOR + 0.1));
		context.waitTicks(40);
		onServer((level, player) -> check(
			all(level, AbstractContraptionEntity.class).stream().anyMatch(Entity::isPassenger),
			"minecart: no contraption rides the cart"
		));
		compare("minecart", AbstractContraptionEntity.class, 1);
		context.takeScreenshot("entity-minecart");
		world.getServer().runCommand("kill @e[type=!minecraft:player]");
		clear();
	}

	private void train() {
		TrainLine line = world.getServer().computeOnServer(server -> new TrainLine(server.overworld(), new BlockPos(-20, FLOOR, 10)));
		world.getServer().runCommand("gamemode spectator @a");
		moveTo(world, -15.5, FLOOR + 6, 6.5, 0, 25);
		context.waitTicks(20);
		onServer((level, player) -> check(line.placeTrain(), "train: can't assemble at the station"));
		context.waitTicks(10);
		context.takeScreenshot("entity-train-blocks");
		Train train = world.getServer().computeOnServer(server -> line.assemble());
		if (train == null) {
			problem("train: none was assembled");
			return;
		}
		context.waitTicks(10);
		compare("standing train", AbstractContraptionEntity.class, 1);
		context.takeScreenshot("entity-train-standing");
		onServer((level, player) -> line.sendToEnd(train));
		context.waitTicks(20);
		context.takeScreenshot("entity-train-leaving");
		moveTo(world, 9.5, FLOOR + 6, 6.5, 0, 25);
		world.getServer().waitFor(server -> line.hasArrived(train), 600);
		context.waitTicks(20);
		compare("arrived train", AbstractContraptionEntity.class, 1);
		context.takeScreenshot("entity-train-arrived");
		drive(train);
		onServer((level, player) -> {
			check(line.end.tryDisassembleTrain(player), "train: can't be taken apart");
			check(line.isTakenApart(line.end), "train: the blocks were not placed back");
		});
		context.waitTicks(10);
		context.takeScreenshot("entity-train-apart");
	}

	/** Rides on the burner behind the controls, drives away and back into the station. */
	private void drive(Train train) {
		world.getServer().runCommand("gamemode creative @a");
		// Spectators fly, and that stays on
		onServer((level, player) -> {
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
		});
		moveTo(world, 8.5, FLOOR + 5, 13.5, -90, 50);
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		check(context.computeOnClient(client -> ControlsHandler.getContraption() != null), "train: a click doesn't take the controls");
		Vec3 before = playerPosition();
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(15);
		context.takeScreenshot("entity-train-driving");
		context.waitTicks(10);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(20);
		Vec3 after = playerPosition();
		check(after.distanceTo(before) > 1, "train: it doesn't take the driver along, they are at " + after + " after " + before);
		compare("driven train", AbstractContraptionEntity.class, 1);
		check(world.getServer().computeOnServer(server -> train.getCurrentStation() == null), "train: it can't be driven out of the station");
		context.getInput().holdKey(options -> options.keyDown);
		context.waitTicks(15);
		context.getInput().holdKey(options -> options.keyJump);
		try {
			world.getServer().waitFor(server -> train.getCurrentStation() != null, 200);
		} catch (AssertionError e) {
			problem("train: it can't be driven back into the station");
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.getInput().releaseKey(options -> options.keyDown);
		context.takeScreenshot("entity-train-back");
		context.getInput().holdKeyFor(InputConstants.KEY_ESCAPE, 2);
		context.setScreen(() -> null);
		context.waitTicks(10);
		check(context.computeOnClient(client -> ControlsHandler.getContraption() == null), "train: escape doesn't leave the controls");
	}

	private Vec3 playerPosition() {
		return context.computeOnClient(client -> client.player.position());
	}

	/** Every entity of a kind has to be at the same place on both sides. */
	private void compare(String name, Class<? extends Entity> type, int count) {
		Map<Integer, Vec3> server = new HashMap<>();
		Map<Integer, AABB> boxes = new HashMap<>();
		onServer((level, player) -> all(level, type).forEach(entity -> {
			server.put(entity.getId(), entity.position());
			boxes.put(entity.getId(), entity.getBoundingBox());
		}));
		check(server.size() == count, name + ": the server has " + server.size() + " instead of " + count);
		context.runOnClient(client -> server.forEach((id, position) -> {
			Entity entity = client.level.getEntity(id);
			if (entity == null) {
				problem(name + ": missing on the client");
				return;
			}
			String kind = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
			if (entity.position().distanceTo(position) > 0.6) {
				problem(name + ": " + kind + " is at " + entity.position() + " instead of " + position);
			}
			AABB box = entity.getBoundingBox();
			AABB wanted = boxes.get(id);
			if (Math.abs(box.getXsize() - wanted.getXsize()) > 0.01 || Math.abs(box.getYsize() - wanted.getYsize()) > 0.01) {
				problem(name + ": " + kind + " has the box " + box + " instead of " + wanted);
			}
		}));
	}

	private void check(boolean condition, String problem) {
		if (!condition) {
			problem(problem);
		}
	}

	private void clear() {
		world.getServer().runCommand("fill -8 %s -1 8 %s 8 minecraft:air".formatted(FLOOR, FLOOR + 10));
		world.getServer().runCommand("fill -8 %s -1 8 %s 8 minecraft:grass_block".formatted(FLOOR - 1, FLOOR - 1));
		moveTo(world, 0.5, FLOOR, 0.5, 0, 0);
		context.waitTicks(10);
	}

	private static <T extends Entity> List<T> all(ServerLevel level, Class<T> type) {
		return level.getEntitiesOfClass(type, new AABB(-64, FLOOR - 4, -64, 64, FLOOR + 40, 64));
	}

	private void onServer(ServerAction action) {
		world.getServer().runOnServer(server -> action.run(server.overworld(), server.getPlayerList().getPlayers().getFirst()));
	}

	private interface ServerAction {
		void run(ServerLevel level, ServerPlayer player);
	}
}
