package com.zurrtum.create.client.gametest;

import com.zurrtum.create.client.ponder.foundation.PonderIndex;
import com.zurrtum.create.client.ponder.foundation.PonderScene;
import com.zurrtum.create.client.ponder.foundation.registration.PonderSceneRegistry;
import com.zurrtum.create.client.ponder.foundation.ui.PonderUI;
import com.zurrtum.create.gametest.StructureCheck;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Checks that every ponder schematic is read in full, then plays every scene to its end,
 * with screenshots halfway and at the end.
 */
public class TestPonder extends ClientTest {
	@Override
	protected void run(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(this::checkSchematics);

		// A scene is registered once for each item it explains. Once is enough here.
		Map<String, Identifier> scenes = new TreeMap<>();
		context.runOnClient(client -> PonderIndex.getSceneAccess().getRegisteredEntries()
			.forEach(entry -> scenes.putIfAbsent(entry.getValue().getSchematicLocation().getPath(), entry.getKey())));
		System.out.println("PONDER " + scenes.size() + " schematics");
		for (Identifier item : List.copyOf(new TreeMap<>(scenes).values()).stream().distinct().toList()) {
			int count = context.computeOnClient(client -> PonderIndex.getSceneAccess().compile(item).size());
			for (int i = 0; i < count; i++) {
				int index = i;
				String name = "ponder-" + item.getPath().replace('/', '_') + "-" + i;
				try {
					PonderScene scene = context.computeOnClient(client -> PonderIndex.getSceneAccess().compile(item).get(index));
					if (context.computeOnClient(client -> isEmpty(scene))) {
						problem(name + " has no blocks");
					}
					context.setScreen(() -> new Viewer(scene));
					context.waitTicks(5);
					context.runOnClient(client -> scene.seekToTime(client, scene.getTotalTime() / 2));
					context.waitTicks(10);
					context.takeScreenshot(name + "-a");
					context.runOnClient(client -> scene.seekToTime(client, scene.getTotalTime() - 15));
					context.waitTicks(10);
					context.takeScreenshot(name + "-b");
				} catch (RuntimeException | Error e) {
					e.printStackTrace();
					problem(name + ": " + e);
				}
			}
		}
		context.setScreen(() -> null);
	}

	private void checkSchematics(Minecraft client) {
		Map<String, String> problems = new TreeMap<>();
		PonderIndex.getSceneAccess().getRegisteredEntries().stream()
			.map(entry -> entry.getValue().getSchematicLocation())
			.distinct()
			.forEach(id -> {
				String name = id.getPath();
				try (InputStream stream = client.getResourceManager().open(id.withPath("ponder/" + name + ".nbt"))) {
					CompoundTag schematic = PonderSceneRegistry.readSchematic(stream);
					StructureCheck.findUnknownBlocks(name, schematic, problems);
					StructureCheck.findUnreadData(name, schematic, client.level, BlockPos.ZERO, problems);
				} catch (IOException | RuntimeException e) {
					e.printStackTrace();
					problem(name + ": " + e);
				}
			});
		problems.forEach((path, value) -> problem("not read: " + path + " = " + value));
	}

	private static boolean isEmpty(PonderScene scene) {
		return BlockPos.betweenClosedStream(scene.getBounds()).allMatch(pos -> scene.getLevel().getBlockState(pos).isAir());
	}

	private static class Viewer extends PonderUI {
		private Viewer(PonderScene scene) {
			super(List.of(scene));
		}
	}
}
