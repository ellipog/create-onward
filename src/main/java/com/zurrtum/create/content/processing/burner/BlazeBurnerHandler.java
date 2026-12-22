package com.zurrtum.create.content.processing.burner;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity.FuelType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class BlazeBurnerHandler {
    /**
     * @return true when the projectile is used up
     */
    public static boolean onProjectileHit(Projectile projectile, HitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        if (projectile instanceof ThrownEgg) {
            return feedEgg(projectile, hit);
        }
        if (projectile instanceof AbstractThrownPotion potion && !potion.level().isClientSide()) {
            PotionContents contents = potion.getItem().get(DataComponents.POTION_CONTENTS);
            if (contents != null && contents.is(Potions.WATER) && !contents.hasEffects()) {
                extinguish(potion.level(), (BlockHitResult) hit);
            }
        }
        return false;
    }

    private static boolean feedEgg(Projectile egg, HitResult hit) {
        Level level = egg.level();
        BlockPos pos = BlockPos.containing(hit.getLocation());
        if (!(level.getBlockEntity(pos) instanceof BlazeBurnerBlockEntity burner)) {
            return false;
        }

        egg.setDeltaMovement(Vec3.ZERO);
        egg.discard();
        if (level.isClientSide()) {
            return true;
        }

        if (!burner.isCreative() && burner.activeFuel != FuelType.SPECIAL) {
            burner.activeFuel = FuelType.NORMAL;
            burner.remainingBurnTime = Math.clamp(
                burner.remainingBurnTime + 80,
                0,
                BlazeBurnerBlockEntity.MAX_HEAT_CAPACITY
            );
            burner.updateBlockState();
            burner.notifyUpdate();
        }
        AllSoundEvents.BLAZE_MUNCH.playOnServer(level, burner.getBlockPos());
        return true;
    }

    private static void extinguish(Level level, BlockHitResult hit) {
        Direction face = hit.getDirection();
        BlockPos pos = hit.getBlockPos().relative(face);
        extinguishLitBurner(level, pos);
        extinguishLitBurner(level, hit.getBlockPos());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            extinguishLitBurner(level, pos.relative(side));
        }
    }

    private static void extinguishLitBurner(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(AllBlocks.LIT_BLAZE_BURNER)) {
            return;
        }
        float pitch = 2.6f + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8f;
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, pitch);
        level.setBlockAndUpdate(pos, AllBlocks.BLAZE_BURNER.defaultBlockState());
    }
}
