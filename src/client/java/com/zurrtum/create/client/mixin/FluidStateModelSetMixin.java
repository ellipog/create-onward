package com.zurrtum.create.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.AllFluidConfigs;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.Map;

@Mixin(FluidStateModelSet.class)
public class FluidStateModelSetMixin {
    @ModifyReturnValue(method = "bake(Lnet/minecraft/client/resources/model/sprite/MaterialBaker;)Ljava/util/Map;", at = @At("RETURN"))
    private static Map<Fluid, FluidModel> bake(
        Map<Fluid, FluidModel> original,
        @Local(argsOnly = true) MaterialBaker materials
    ) {
        Map<Fluid, FluidModel> models = new HashMap<>(original);
        AllFluidConfigs.MODEL.forEach((fluid, unbaked) -> models.put(
            fluid,
            unbaked.bake(materials, () -> BuiltInRegistries.FLUID.getKey(fluid).toString())
        ));
        return Map.copyOf(models);
    }
}
