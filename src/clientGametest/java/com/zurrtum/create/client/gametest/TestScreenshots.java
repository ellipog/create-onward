package com.zurrtum.create.client.gametest;

import com.zurrtum.create.client.flywheel.api.backend.Backend;
import com.zurrtum.create.client.flywheel.api.backend.BackendManager;
import com.zurrtum.create.client.flywheel.impl.FabricFlwConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;

/**
 * Takes a screenshot of the test structures with every Flywheel backend.
 */
public class TestScreenshots implements FabricClientGameTest {
	private static final List<String> BACKENDS = List.of("flywheel:off", "flywheel:instancing", "flywheel:indirect");

	@Override
	public void runTest(ClientGameTestContext context) {
		context.takeScreenshot("title");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set noon");
			world.getServer().runOnServer(server -> place(server.overworld()));
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("tp @a 24 -44 -14 0 40");
			world.getConnection().waitForChunksRender();
			for (String name : BACKENDS) {
				context.runOnClient(client -> {
					FabricFlwConfig.INSTANCE.client.backend.set(name);
					client.levelExtractor.allChanged();
				});
				world.getConnection().waitForChunksRender();
				context.waitTicks(40);
				String used = context.computeOnClient(client -> Backend.REGISTRY.getIdOrThrow(BackendManager.currentBackend()).toString());
				System.out.println("BACKEND asked " + name + ", got " + used);
				context.takeScreenshot("structures-" + name.replace("flywheel:", ""));
			}
		}
	}

	private static void place(ServerLevel level) {
		StructureTemplateManager structures = level.getServer().getStructureTemplateManager();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(0, -60, 0);
		int depth = 0;
		for (Identifier id : structures.listTemplates().filter(id -> id.getNamespace().equals("create")).sorted().toList()) {
			StructureTemplate structure = structures.get(id).orElseThrow();
			Vec3i size = structure.getSize();
			if (pos.getX() + size.getX() > 48) {
				pos.set(0, -60, pos.getZ() + depth + 2);
				depth = 0;
			}
			structure.placeInWorld(level, pos.immutable(), pos.immutable(), new StructurePlaceSettings(), level.getRandom(), Block.UPDATE_CLIENTS);
			pos.move(size.getX() + 2, 0, 0);
			depth = Math.max(depth, size.getZ());
		}
	}
}
