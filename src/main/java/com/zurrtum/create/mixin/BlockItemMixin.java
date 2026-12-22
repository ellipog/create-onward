package com.zurrtum.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.equipment.symmetryWand.SymmetryPlacementContext;
import com.zurrtum.create.foundation.item.CustomBlockPlaceContext;
import com.zurrtum.create.foundation.item.ItemPlacementSoundContext;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(BlockItem.class)
public class BlockItemMixin {
    @WrapOperation(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", at = @At(value = "NEW", target = "(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/item/context/BlockPlaceContext;"))
    private BlockPlaceContext replaceContext(UseOnContext context, Operation<BlockPlaceContext> original) {
        if (context instanceof CustomBlockPlaceContext placementContext) {
            return placementContext;
        }
        return original.call(context);
    }

    @WrapOperation(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BlockItem;getPlacementState(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/level/block/state/BlockState;"))
    @Nullable
    private BlockState placeMirroredState(
        BlockItem instance,
        BlockPlaceContext placeContext,
        Operation<@Nullable BlockState> original
    ) {
        if (placeContext instanceof SymmetryPlacementContext context) {
            BlockState state = context.getMirroredState();
            if (state != null) {
                return state;
            }
        }
        return original.call(instance, placeContext);
    }

    @WrapOperation(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getSounds(Lnet/minecraft/world/level/LevelReader;)Lnet/minecraft/world/level/block/sounds/BlockSoundSet;"))
    private BlockSoundSet replaceSounds(
        BlockState instance,
        LevelReader level,
        Operation<BlockSoundSet> original,
        @Local(argsOnly = true) BlockPlaceContext placeContext
    ) {
        BlockSoundSet sounds = original.call(instance, level);
        if (!(placeContext instanceof ItemPlacementSoundContext context)) {
            return sounds;
        }
        SoundEvent sound = context.getSound();
        return new BlockSoundSet(
            context.getVolume(),
            context.getPitch(),
            sounds.breakSound(),
            sounds.stepSound(),
            sound == null ? sounds.placeSound() : Optional.of(Holder.direct(sound)),
            sounds.hitSound(),
            sounds.fallSound()
        );
    }
}
