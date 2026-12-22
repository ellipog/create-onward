package com.zurrtum.create.client.gametest;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.Create;
import com.zurrtum.create.client.content.schematics.client.SchematicEditScreen;
import com.zurrtum.create.client.content.schematics.client.tools.ToolType;
import com.zurrtum.create.client.content.schematics.table.SchematicTableScreen;
import com.zurrtum.create.content.schematics.SchematicExport;
import com.zurrtum.create.content.schematics.table.SchematicTableBlockEntity;
import com.zurrtum.create.foundation.utility.CreatePaths;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Saves a few blocks as a schematic, uploads it at a table, places the preview and prints it.
 */
public class TestSchematics extends ClientTest {
	private static final BlockState[] BLOCKS = {
		Blocks.OAK_PLANKS.defaultBlockState(),
		AllBlocks.LARGE_COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.Z),
		AllBlocks.ANDESITE_ENCASED_SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.X),
		AllBlocks.FLUID_TANK.defaultBlockState()
	};

	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode creative @a");
		BlockPos source = floor(20, 20);
		BlockPos table = floor(0, 2);
		world.getServer().runOnServer(server -> {
			for (int i = 0; i < BLOCKS.length; i++) {
				server.overworld().setBlock(source.offset(i, 0, 0), BLOCKS[i], Block.UPDATE_ALL);
			}
			if (SchematicExport.saveSchematic(
				CreatePaths.SCHEMATICS_DIR, "gametest", true, server.overworld(), source, source.offset(BLOCKS.length - 1, 0, 0)) == null) {
				problem("the schematic was not saved");
			}
			server.overworld().setBlockAndUpdate(table, AllBlocks.SCHEMATIC_TABLE.defaultBlockState());
			((SchematicTableBlockEntity) server.overworld().getBlockEntity(table)).inventory.setItem(0, new ItemStack(AllItems.EMPTY_SCHEMATIC));
		});
		moveTo(world, 0.5, FLOOR, 0.5, 0, 20);
		context.waitTicks(10);
		context.getInput().lookAt(table);
		context.waitTick();
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(SchematicTableScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("schematic-table");
		context.runOnClient(client -> Create.SCHEMATIC_SENDER.startNewUpload(client, "gametest.nbt"));
		world.getServer().waitFor(server ->
			!((SchematicTableBlockEntity) server.overworld().getBlockEntity(table)).inventory.getItem(1).isEmpty());
		context.waitTicks(5);
		context.takeScreenshot("schematic-uploaded");
		context.runOnClient(client -> client.gui.screen().onClose());

		world.getServer().runOnServer(server -> {
			ItemStack schematic = ((SchematicTableBlockEntity) server.overworld().getBlockEntity(table)).inventory.removeItem(1, 1);
			server.getPlayerList().getPlayers().getFirst().getInventory().setSelectedItem(schematic);
			server.overworld().removeBlock(table, false);
		});
		moveTo(world, 0.5, FLOOR, 0.5, 0, 25);
		context.waitTicks(10);
		context.takeScreenshot("schematic-in-hand");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		context.takeScreenshot("schematic-deployed");
		if (!context.computeOnClient(client -> Create.SCHEMATIC_HANDLER.isDeployed())) {
			problem("a click doesn't place the preview");
		}

		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(SchematicEditScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("schematic-edit");
		context.getInput().releaseKey(options -> options.keyShift);
		context.runOnClient(client -> client.gui.screen().onClose());
		context.waitTicks(3);

		BlockPos anchor = context.computeOnClient(client -> Create.SCHEMATIC_HANDLER.getTransformation().getAnchor());
		context.runOnClient(client -> Create.SCHEMATIC_HANDLER.equip(ToolType.PRINT));
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			for (int i = 0; i < BLOCKS.length; i++) {
				BlockState state = server.overworld().getBlockState(anchor.offset(i, 0, 0));
				if (!state.is(BLOCKS[i].getBlock())) {
					problem("printed " + state + " instead of " + BLOCKS[i]);
				}
			}
			server.getPlayerList().getPlayers().getFirst().getInventory().clearContent();
		});
		context.waitTicks(5);
		context.takeScreenshot("schematic-printed");
	}
}
