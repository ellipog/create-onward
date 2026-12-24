package com.zurrtum.create.client.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * A test in a new flat world. Runs only the tests named in {@code -PclientTests=TestPonder,TestScreens} if there are any.
 */
public abstract class ClientTest implements FabricClientGameTest {
	/** The first free block above the ground of the test world. */
	protected static final int FLOOR = -60;

	private static final List<String> PROBLEMS = new ArrayList<>();

	protected abstract void run(ClientGameTestContext context, TestSingleplayerContext world);

	protected TestSingleplayerContext createWorld(ClientGameTestContext context) {
		return context.worldBuilder().create();
	}

	@Override
	public final void runTest(ClientGameTestContext context) {
		String only = System.getProperty("create-onward.clientTests");
		if (only != null && !List.of(only.split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		System.out.println("TEST " + getClass().getSimpleName());
		try (TestSingleplayerContext world = createWorld(context)) {
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			run(context, world);
		}
	}

	/** Notes a problem. The other tests still run and the whole run fails at the end. */
	protected void problem(String problem) {
		String line = getClass().getSimpleName() + ": " + problem;
		System.out.println("PROBLEM " + line);
		PROBLEMS.add(line);
	}

	/** Stands the player at a position, looking the given way. */
	protected static void moveTo(TestSingleplayerContext world, double x, double y, double z, float yaw, float pitch) {
		world.getServer().runCommand("tp @a %s %s %s %s %s".formatted(x, y, z, yaw, pitch));
		world.getConnection().waitForClientboundPackets();
	}

	protected static BlockPos floor(int x, int z) {
		return new BlockPos(x, FLOOR, z);
	}

	/** Comes after all tests. */
	public static class Result implements FabricClientGameTest {
		@Override
		public void runTest(ClientGameTestContext context) {
			if (!PROBLEMS.isEmpty()) {
				throw new AssertionError(String.join("\n", PROBLEMS));
			}
		}
	}
}
