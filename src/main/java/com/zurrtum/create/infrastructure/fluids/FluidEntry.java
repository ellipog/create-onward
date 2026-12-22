package com.zurrtum.create.infrastructure.fluids;

import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FogType;
import org.jspecify.annotations.Nullable;

public class FluidEntry {
    public final FlowableFluid fluid;
    public @Nullable FluidBlock block;

    public FluidEntry() {
        this(virtualProperties());
    }

    public FluidEntry(ResourceKey<Item> bucket) {
        this(virtualProperties().bucketItem(bucket));
    }

    private FluidEntry(Fluid.Properties properties) {
        fluid = new FlowableFluid(this, properties);
    }

    // the same values as water, without its drip particle and dripstone transfer, and with half of a fall left
    private static Fluid.Properties virtualProperties() {
        return Fluid.Properties.of()
            .soundEvent(SoundEvents.BUCKET_FILL)
            .explosionResistance(100)
            .drag(0.8f)
            .fogType(FogType.WATER)
            .useCameraPositionForFogDetection()
            .fallDistanceMultiplier(0.5f)
            .pathfindable();
    }
}
