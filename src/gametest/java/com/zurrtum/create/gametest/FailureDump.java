package com.zurrtum.create.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes the blocks and entities of a failed test to {@code dumps/}, with positions counted the way the tests count them.
 */
public class FailureDump implements GameTestListener {
	public static final boolean ENABLED = Boolean.getBoolean("create-onward.dumpFailures");

	@Override
	public void testStructureLoaded(GameTestInfo test) {
	}

	@Override
	public void testPassed(GameTestInfo test, GameTestRunner runner) {
	}

	@Override
	public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {
	}

	@Override
	public void testFailed(GameTestInfo test, GameTestRunner runner) {
		ServerLevel level = test.getLevel();
		AABB bounds = test.getStructureBounds();
		BlockPos origin = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
		Path file = Path.of("dumps", test.id().getPath() + ".txt");
		try {
			Files.createDirectories(file.getParent());
			try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file))) {
				out.println("origin " + origin.toShortString());
				for (BlockPos pos : BlockPos.betweenClosed(bounds.contract(1, 1, 1))) {
					BlockState state = level.getBlockState(pos);
					if (state.isAir()) {
						continue;
					}
					BlockEntity blockEntity = level.getBlockEntity(pos);
					out.print(pos.subtract(origin).above().toShortString() + ": " + state);
					out.println(blockEntity == null ? "" : " " + blockEntity.saveWithoutMetadata(level.registryAccess()));
				}
				for (Entity entity : level.getEntities((Entity) null, bounds.inflate(1), entity -> true)) {
					TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
					entity.saveWithoutId(output);
					out.println(entity.position().subtract(origin.getX(), origin.getY() - 1, origin.getZ()) + ": " + entity.getType() + " " + output.buildResult());
				}
			}
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
}
