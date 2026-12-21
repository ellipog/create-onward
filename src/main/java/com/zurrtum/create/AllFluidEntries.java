package com.zurrtum.create;

import com.zurrtum.create.infrastructure.fluids.FluidEntry;

public class AllFluidEntries {
    public static final FluidEntry POTION = new FluidEntry();
    public static final FluidEntry TEA = new FluidEntry();
    public static final FluidEntry MILK = new FluidEntry();
    public static final FluidEntry HONEY = new FluidEntry(AllItemIds.HONEY_BUCKET);
    public static final FluidEntry CHOCOLATE = new FluidEntry(AllItemIds.CHOCOLATE_BUCKET);

    public static void init() {
    }
}
