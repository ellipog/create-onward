package com.zurrtum.create.mixin;

import com.zurrtum.create.AllDamageTypes;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantedCountIncreaseFunction.class)
public abstract class EnchantedCountIncreaseFunctionMixin {
    @Unique
    private static final int CRUSHING_WHEEL_LOOTING = 2;

    @Shadow
    @Final
    private Holder<ContextFloatProvider> count;

    @Shadow
    @Final
    private int limit;

    @Shadow
    protected abstract boolean hasLimit();

    @Inject(method = "run", at = @At("TAIL"))
    private void crushingWheelLooting(
        ItemStack stack,
        LootContext context,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        DamageSource source = context.getOptional(LootContextParams.DAMAGE_SOURCE);
        if (source == null || !source.is(AllDamageTypes.CRUSH)) {
            return;
        }
        stack.grow(Math.round(CRUSHING_WHEEL_LOOTING * count.value().getFloat(context)));
        if (hasLimit()) {
            stack.limitSize(limit);
        }
    }
}
