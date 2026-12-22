package com.zurrtum.create.mixin;

import com.zurrtum.create.content.processing.burner.BlazeBurnerHandler;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public class ProjectileMixin {
    @Inject(method = "hitTargetOrDeflectSelf(Lnet/minecraft/world/phys/HitResult;)Lnet/minecraft/world/entity/projectile/ProjectileDeflection;", at = @At("HEAD"), cancellable = true)
    private void hitBlazeBurner(HitResult hitResult, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (BlazeBurnerHandler.onProjectileHit((Projectile) (Object) this, hitResult)) {
            cir.setReturnValue(ProjectileDeflection.NONE);
        }
    }
}
