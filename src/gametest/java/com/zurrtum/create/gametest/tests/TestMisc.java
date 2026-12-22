package com.zurrtum.create.gametest.tests;

import net.minecraft.world.entity.EntityTypes;
import static com.zurrtum.create.gametest.CreateGameTestHelper.FIFTEEN_SECONDS;
import static com.zurrtum.create.gametest.CreateGameTestHelper.TEN_SECONDS;

import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.zurrtum.create.content.schematics.SchematicExport;
import com.zurrtum.create.content.schematics.SchematicItem;
import com.zurrtum.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.zurrtum.create.content.schematics.cannon.SchematicannonBlockEntity.State;
import com.zurrtum.create.content.trains.schedule.Schedule;
import com.zurrtum.create.content.trains.schedule.ScheduleEntry;
import com.zurrtum.create.content.trains.schedule.ScheduleItem;
import com.zurrtum.create.foundation.utility.CreatePaths;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.TagParser;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.material.Fluids;

import java.nio.file.Files;
import java.nio.file.Path;

public class TestMisc extends CreateGameTests {
	@GameTest(structure = "create:misc/schematicannon", maxTicks = FIFTEEN_SECONDS, skyAccess = true)
	public static void schematicannon(CreateGameTestHelper helper) {
		// load the structure
		BlockPos whiteEndBottom = helper.absolutePos(new BlockPos(5, 2, 1));
		BlockPos redEndTop = helper.absolutePos(new BlockPos(5, 4, 7));
		ServerLevel level = helper.getLevel();
		SchematicExport.saveSchematic(
			CreatePaths.UPLOADED_SCHEMATICS_DIR.resolve("Deployer"), "schematicannon_gametest", true,
			level, whiteEndBottom, redEndTop
		);
		ItemStack schematic =
			SchematicItem.create(level, "schematicannon_gametest.nbt", "Deployer");
		// deploy to pos
		BlockPos anchor = helper.absolutePos(new BlockPos(1, 2, 1));
		schematic.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);
		schematic.set(AllDataComponents.SCHEMATIC_ANCHOR, anchor);
		// setup cannon
		BlockPos cannonPos = new BlockPos(3, 2, 6);
		SchematicannonBlockEntity cannon = helper.getBlockEntity(AllBlockEntityTypes.SCHEMATICANNON, cannonPos);
		cannon.inventory.setItem(0, schematic);
		// run
		cannon.state = State.RUNNING;
		cannon.statusMsg = "running";
		helper.succeedWhen(() -> {
			if (cannon.state != State.STOPPED) {
				helper.fail("Schematicannon not done");
			}
			BlockPos lastBlock = new BlockPos(1, 4, 7);
			helper.assertBlockPresent(Blocks.WOOL.red(), lastBlock);
		});
	}

	/** A schematic saved by Create for NeoForge 1.21.1, uploaded to the server. */
	@GameTest
	public static void neoForgeSchematicKeepsContents(CreateGameTestHelper helper) throws Exception {
		CompoundTag saved = TagParser.parseCompoundFully("""
			{
				DataVersion: 3955,
				size: [3, 1, 1],
				entities: [],
				palette: [{Name: "create:item_vault"}, {Name: "create:fluid_tank"}, {Name: "minecraft:barrel"}],
				blocks: [
					{state: 0, pos: [0, 0, 0], nbt: {
						id: "create:item_vault", Size: 1, Length: 1,
						Inventory: {Size: 20, Items: [{Slot: 4, id: "minecraft:grass_block", count: 3}]}
					}},
					{state: 1, pos: [1, 0, 0], nbt: {
						id: "create:fluid_tank", Size: 1, Height: 1, Window: 1b,
						TankContent: {Fluid: {id: "minecraft:lava", amount: 2000}}
					}},
					{state: 2, pos: [2, 0, 0], nbt: {
						id: "minecraft:barrel",
						Items: [{Slot: 0b, id: "create:schedule", count: 1, components: {"create:train_schedule": {
							Cyclic: 1b,
							Entries: [{
								Instruction: {Id: "create:destination", Data: {Text: "Station"}},
								Conditions: [[{Id: "create:delay", Data: {Value: 5, TimeUnit: 1}}]]
							}]
						}}}]
					}}
				]
			}""");
		Path folder = CreatePaths.UPLOADED_SCHEMATICS_DIR.resolve("NeoForge");
		Files.createDirectories(folder);
		NbtIo.writeCompressed(saved, folder.resolve("saved_on_neoforge.nbt"));
		ServerLevel level = helper.getLevel();
		ItemStack schematic = SchematicItem.create(level, "saved_on_neoforge.nbt", "NeoForge");
		helper.assertValueEqual(schematic.get(AllDataComponents.SCHEMATIC_BOUNDS), new Vec3i(3, 1, 1), "size");
		BlockPos vault = new BlockPos(3, 2, 3);
		BlockPos anchor = helper.absolutePos(vault);
		SchematicItem.loadSchematic(level, schematic).placeInWorld(
			level,
			anchor,
			anchor,
			SchematicItem.getSettings(schematic),
			level.getRandom(),
			Block.UPDATE_ALL
		);
		helper.runAfterDelay(5, () -> {
			helper.assertContainerContains(vault, new ItemStack(Items.GRASS_BLOCK, 3));
			helper.assertFluidPresent(new FluidStack(Fluids.LAVA, 2 * BucketFluidInventory.CAPACITY), vault.east());
			ItemStack item = helper.getBlockEntity(BlockEntityTypes.BARREL, vault.east(2)).getItem(0);
			Schedule schedule = ScheduleItem.getSchedule(level.registryAccess(), item);
			ScheduleEntry entry = schedule.entries.getFirst();
			helper.assertValueEqual(entry.conditions.size(), 1, "columns");
			helper.assertValueEqual(entry.conditions.getFirst().size(), 1, "conditions");
			helper.succeed();
		});
	}

	@GameTest(structure = "create:misc/shearing", maxTicks = CreateGameTestHelper.FIVE_SECONDS, skyAccess = true)
	public static void shearing(CreateGameTestHelper helper) {
		BlockPos sheepPos = new BlockPos(2, 1, 2);
		Sheep sheep = helper.getFirstEntity(EntityTypes.SHEEP, sheepPos);
		sheep.shear(helper.getLevel(), SoundSource.NEUTRAL, new ItemStack(Items.SHEARS));
		helper.succeedWhen(() -> {
			helper.assertItemEntityPresent(Items.WOOL.white(), sheepPos, 2);
		});
	}

	@GameTest(structure = "create:misc/smart_observer_blocks", maxTicks = CreateGameTestHelper.FIVE_SECONDS, skyAccess = true)
	public static void smartObserverBlocks(CreateGameTestHelper helper) {
		BlockPos lever = new BlockPos(2, 2, 1);
		BlockPos leftLamp = new BlockPos(3, 4, 3);
		BlockPos rightLamp = new BlockPos(1, 4, 3);
		helper.pullLever(lever);
		helper.succeedWhen(() -> {
			helper.assertBlockProperty(leftLamp, RedstoneLampBlock.LIT, true);
			helper.assertBlockProperty(rightLamp, RedstoneLampBlock.LIT, false);
		});
	}

	@GameTest(structure = "create:misc/threshold_switch_pulley", maxTicks = CreateGameTestHelper.FIVE_SECONDS, skyAccess = true)
	public static void thresholdSwitchPulley(CreateGameTestHelper helper) {
		BlockPos lever = new BlockPos(3, 7, 1);
		BlockPos switchPos = new BlockPos(1, 6, 1);
		BlockPos finalPos = new BlockPos(2, 2, 1);
		helper.runAfterDelay(10, () -> helper.pullLever(lever));
		helper.succeedWhen(() -> {
			ThresholdSwitchBlockEntity switchBe = helper.getBlockEntity(AllBlockEntityTypes.THRESHOLD_SWITCH, switchPos);
			int level = switchBe.getStockLevel();
			int expectedLevel = helper.absolutePos(finalPos).getY();
			if (level != expectedLevel)
				helper.fail("Unexpected level: " + level);
		});
	}

	@GameTest(structure = "create:misc/netherite_backtank", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void netheriteBacktank(CreateGameTestHelper helper) {
		BlockPos lava = new BlockPos(2, 2, 3);
		BlockPos zombieSpawn = lava.above(2);
		BlockPos armorStandPos = new BlockPos(2, 2, 1);
		helper.runAtTickTime(5, () -> {
			Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, zombieSpawn);
			ArmorStand armorStand = helper.getFirstEntity(EntityTypes.ARMOR_STAND, armorStandPos);
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				zombie.setItemSlot(slot, armorStand.getItemBySlot(slot).copy());
			}
		});
		helper.succeedWhen(() -> {
			helper.assertSecondsPassed(9);
			helper.assertEntityPresent(EntityTypes.ZOMBIE, lava);
		});
	}

	@GameTest(structure = "create:misc/nixie_tube_power", maxTicks = TEN_SECONDS, skyAccess = true)
	public static void nixieTubePower(CreateGameTestHelper helper) {
		BlockPos nixieTube1 = new BlockPos(1, 2, 2);
		BlockPos nixieTube2 = new BlockPos(2, 3, 2);
		BlockPos nixieTube3 = new BlockPos(3, 3, 2);

		BlockPos lever1 = new BlockPos(1, 2, 1);
		BlockPos lever2 = new BlockPos(2, 4, 1);
		BlockPos lever3 = new BlockPos(3, 2, 1);

		helper.startSequence()

			// Make sure signal strength is correct
			.thenExecute(() -> helper.powerLever(lever3))
			.thenExecuteAfter(10, () -> helper.assertNixiePower(nixieTube1, 12))

			// Make sure it displays the best signal strength
			.thenExecute(() -> helper.powerLever(lever1))
			.thenExecuteAfter(10, () -> helper.assertNixiePower(nixieTube1, 15))

			// Make sure other nixie tubes don't get powered by redstone that isn't directly targeting them
			// Regression test for: https://github.com/Creators-of-Create/Create/issues/8734
			.thenExecute(() -> {
				helper.assertNixiePower(nixieTube2, 0);
				helper.assertNixiePower(nixieTube3, 0);
			})

			// Reset the other levers
			.thenExecute(() -> {
				helper.unpowerLever(lever1);
				helper.unpowerLever(lever3);
			})

			// Make sure nixie tubes don't send power between themselves
			.thenExecute(() -> helper.powerLever(lever2))
			.thenExecuteAfter(10, () -> {
				helper.assertNixiePower(nixieTube2, 15);
				helper.assertNixiePower(nixieTube3, 0);
			})

			// :)
			.thenSucceed();
	}
}
