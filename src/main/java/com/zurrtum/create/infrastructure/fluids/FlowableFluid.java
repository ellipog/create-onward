package com.zurrtum.create.infrastructure.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;

public class FlowableFluid extends WaterFluid {
    private final FluidEntry entry;

    public FlowableFluid(FluidEntry entry, Properties properties) {
        super(properties);
        this.entry = entry;
    }

    public FluidEntry getEntry() {
        return entry;
    }

    @Override
    public void animateTick(Level world, BlockPos pos, FluidState state, RandomSource random) {
    }

    @Override
    public BlockState createLegacyBlock(FluidState state) {
        if (entry.block == null) {
            return Blocks.AIR.defaultBlockState();
        }
        return entry.block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    protected void spreadTo(
        LevelAccessor world,
        BlockPos pos,
        BlockState state,
        Direction direction,
        FluidState fluidState
    ) {
        if (state.getBlock() instanceof LiquidBlockContainer || state.getFluidState().isEmpty()) {
            super.spreadTo(world, pos, state, direction, fluidState);
        }
    }

    @Override
    public int getDropOff(LevelReader world) {
        return 2;
    }

    @Override
    public int getSlopeFindDistance(LevelReader world) {
        return 3;
    }

    @Override
    public int getTickDelay(LevelReader world) {
        return 25;
    }

    @Override
    protected boolean canConvertToSource(ServerLevel world) {
        return false;
    }

    @Override
    public boolean canBeReplacedWith(
        FluidState state,
        BlockGetter world,
        BlockPos pos,
        FluidState other,
        Direction direction
    ) {
        return false;
    }
}
