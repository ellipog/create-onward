package com.zurrtum.create.content.fluids;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllFluids;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class AllFlowCollision {
    public static final Map<FlowEntry, BlockState> Flow = new HashMap<>();
    public static final Map<SpillEntry, BlockState> Spill = new HashMap<>();

    public static void register() {
        Flow.put(new FlowEntry(Fluids.WATER, Fluids.LAVA), Blocks.COBBLESTONE.defaultBlockState());
        Flow.put(new FlowEntry(Fluids.LAVA, AllFluids.HONEY), AllBlocks.LIMESTONE.defaultBlockState());
        Flow.put(new FlowEntry(Fluids.LAVA, AllFluids.CHOCOLATE), AllBlocks.SCORIA.defaultBlockState());
        spill(Fluids.LAVA, Fluids.WATER, Blocks.OBSIDIAN, Blocks.COBBLESTONE);
        // They leave a lava source alone
        Spill.put(
            new SpillEntry(Fluids.LAVA, false, AllFluids.HONEY),
            AllBlocks.LIMESTONE.defaultBlockState()
        );
        Spill.put(
            new SpillEntry(Fluids.LAVA, false, AllFluids.CHOCOLATE),
            AllBlocks.SCORIA.defaultBlockState()
        );
        spill(Fluids.WATER, Fluids.LAVA, Blocks.STONE, Blocks.COBBLESTONE);
        spill(AllFluids.HONEY, Fluids.LAVA, AllBlocks.LIMESTONE, AllBlocks.LIMESTONE);
        spill(AllFluids.CHOCOLATE, Fluids.LAVA, AllBlocks.SCORIA, AllBlocks.SCORIA);
    }

    private static void spill(Fluid worldFluid, Fluid pipeFluid, Block fromSource, Block fromFlowing) {
        Spill.put(new SpillEntry(worldFluid, true, pipeFluid), fromSource.defaultBlockState());
        Spill.put(new SpillEntry(worldFluid, false, pipeFluid), fromFlowing.defaultBlockState());
    }

    private static abstract class Entry {
        private final Fluid a;
        private final Fluid b;

        public Entry(Fluid a, Fluid b) {
            this.a = a;
            this.b = b;
        }

        @Override
        public boolean equals(Object o) {
            if (o instanceof Entry entry) {
                return entry.a == a && entry.b == b;
            }
            return false;
        }

        @Override
        public int hashCode() {
            return Objects.hash(a, b);
        }
    }

    public record SpillEntry(Fluid worldFluid, boolean worldSource, Fluid pipeFluid) {
    }

    public static class FlowEntry extends Entry {
        public FlowEntry(Fluid firstFluid, Fluid secondFluid) {
            this(
                firstFluid,
                secondFluid,
                BuiltInRegistries.FLUID.getId(firstFluid) > BuiltInRegistries.FLUID.getId(secondFluid)
            );
        }

        private FlowEntry(Fluid firstFluid, Fluid secondFluid, boolean reverse) {
            super(reverse ? secondFluid : firstFluid, reverse ? firstFluid : secondFluid);
        }
    }
}
