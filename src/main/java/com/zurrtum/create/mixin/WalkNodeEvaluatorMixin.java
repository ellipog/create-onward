package com.zurrtum.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.AllFluidTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WalkNodeEvaluator.class)
public class WalkNodeEvaluatorMixin {
    @ModifyReturnValue(method = "getPathTypeFromState(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/pathfinder/PathType;", at = @At("RETURN"))
    private static PathType walkAsInWater(
        PathType original,
        @Local(argsOnly = true) BlockGetter level,
        @Local(argsOnly = true) BlockPos pos
    ) {
        if (original == PathType.OPEN && level.getFluidState(pos).is(AllFluidTags.WATER_PHYSICS)) {
            return PathType.WATER;
        }
        return original;
    }
}
