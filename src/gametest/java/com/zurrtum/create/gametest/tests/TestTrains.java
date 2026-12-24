package com.zurrtum.create.gametest.tests;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import com.zurrtum.create.gametest.TrainLine;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;

/**
 * Create has no working train test, so these are written for this port.
 */
public class TestTrains extends CreateGameTests {
	@GameTest(structure = "create-onward-gametest:train_line", maxTicks = CreateGameTestHelper.THIRTY_SECONDS, skyAccess = true)
	public void trainFollowsSchedule(CreateGameTestHelper helper) {
		TrainLine line = new TrainLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		Train[] train = new Train[1];

		helper.startSequence()
			.thenExecuteAfter(20, () -> helper.assertTrue(line.placeTrain(), "Can't assemble at the station"))
			.thenExecuteAfter(5, () -> {
				train[0] = line.assemble();
				helper.assertTrue(train[0] != null, "No train was assembled");
				helper.assertTrue(!line.isTakenApart(line.start), "The blocks of the train are still there");
				line.sendToEnd(train[0]);
			})
			.thenWaitUntil(() -> helper.assertTrue(line.hasArrived(train[0]), "The train has not arrived"))
			.thenExecuteAfter(20, () -> {
				helper.assertTrue(line.end.tryDisassembleTrain(null), "The train can't be taken apart");
				helper.assertTrue(line.isTakenApart(line.end), "The blocks of the train were not placed back");
				helper.assertTrue(!Create.RAILWAYS.trains.containsKey(train[0].id), "The train still exists");
			})
			.thenSucceed();
	}
}
