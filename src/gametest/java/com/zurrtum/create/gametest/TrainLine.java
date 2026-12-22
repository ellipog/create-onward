package com.zurrtum.create.gametest;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllSchedules;
import com.zurrtum.create.Create;
import com.zurrtum.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.trains.bogey.AbstractBogeyBlock;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.schedule.Schedule;
import com.zurrtum.create.content.trains.schedule.ScheduleEntry;
import com.zurrtum.create.content.trains.schedule.destination.ScheduleInstruction;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

/**
 * A straight track along the x axis with a station near each end and a small train that drives from one to the other.
 */
public class TrainLine {
	public static final int LENGTH = 40;
	public static final int WIDTH = 7;
	private static final int TRACK_Z = 3;

	public final StationBlockEntity start;
	public final StationBlockEntity end;
	private final ServerLevel level;
	private final BlockPos origin;
	private final UUID owner = UUID.randomUUID();

	public TrainLine(ServerLevel level, BlockPos origin) {
		this.level = level;
		this.origin = origin;
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				set(x, 0, z, Blocks.STONE.defaultBlockState());
			}
			set(x, 1, TRACK_Z, AllBlocks.TRACK.defaultBlockState().setValue(TrackBlock.SHAPE, TrackShape.XO));
		}
		start = placeStation(4);
		end = placeStation(30);
	}

	private void set(int x, int y, int z, BlockState state) {
		level.setBlockAndUpdate(origin.offset(x, y, z), state);
	}

	private StationBlockEntity placeStation(int x) {
		BlockPos pos = origin.offset(x, 1, TRACK_Z + 2);
		level.setBlockAndUpdate(pos, AllBlocks.TRACK_STATION.defaultBlockState());
		StationBlockEntity station = (StationBlockEntity) level.getBlockEntity(pos);
		CompoundTag target = station.saveWithoutMetadata(level.registryAccess());
		target.store("TargetTrack", BlockPos.CODEC, new BlockPos(0, 0, -2));
		target.putBoolean("TargetDirection", false);
		station.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), target));
		return station;
	}

	/** Needs the stations to have found their track, which takes a few ticks. */
	public boolean placeTrain() {
		if (start.getStation() == null || end.getStation() == null) {
			return false;
		}
		start.updateName("Start " + owner);
		end.updateName("End " + owner);
		if (!start.enterAssemblyMode(null) || start.getAssemblyDirection() != Direction.WEST) {
			return false;
		}
		// A train faces away from the direction it is assembled in
		set(3, 2, TRACK_Z, AllBlocks.SMALL_BOGEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.X));
		set(3, 3, TRACK_Z, AllBlocks.RAILWAY_CASING.defaultBlockState());
		set(3, 4, TRACK_Z, AllBlocks.TRAIN_CONTROLS.defaultBlockState().setValue(ControlsBlock.FACING, Direction.WEST));
		set(2, 3, TRACK_Z, AllBlocks.RAILWAY_CASING.defaultBlockState());
		set(
			2, 4, TRACK_Z, AllBlocks.BLAZE_BURNER.defaultBlockState()
				.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED)
				.setValue(HorizontalDirectionalBlock.FACING, Direction.EAST)
		);
		level.addFreshEntity(new SuperGlueEntity(
			level,
			AABB.encapsulatingFullBlocks(origin.offset(2, 2, TRACK_Z), origin.offset(3, 4, TRACK_Z))
		));
		return true;
	}

	/** @return the train, or null if none was assembled */
	public Train assemble() {
		start.assemble(owner);
		start.exitAssemblyMode();
		return Create.RAILWAYS.trains.values().stream().filter(train -> owner.equals(train.owner)).findFirst().orElse(null);
	}

	public void sendToEnd(Train train) {
		ScheduleInstruction instruction = AllSchedules.createScheduleInstruction(AllSchedules.DESTINATION);
		CompoundTag data = new CompoundTag();
		data.putString("Text", "End " + owner);
		instruction.setData(level.registryAccess(), data);
		train.runtime.setSchedule(new Schedule(List.of(new ScheduleEntry(instruction, List.of())), false, 0), false);
	}

	public boolean hasArrived(Train train) {
		return train.getCurrentStation() == end.getStation();
	}

	/** Whether the blocks of the train stand at the station, relative to where they stood at the first one. */
	public boolean isTakenApart(StationBlockEntity station) {
		int offset = station.getBlockPos().getX() - start.getBlockPos().getX();
		return level.getBlockState(origin.offset(3 + offset, 2, TRACK_Z)).getBlock() instanceof AbstractBogeyBlock<?>
			&& level.getBlockState(origin.offset(3 + offset, 4, TRACK_Z)).is(AllBlocks.TRAIN_CONTROLS)
			&& level.getBlockState(origin.offset(2 + offset, 4, TRACK_Z)).is(AllBlocks.BLAZE_BURNER);
	}
}
