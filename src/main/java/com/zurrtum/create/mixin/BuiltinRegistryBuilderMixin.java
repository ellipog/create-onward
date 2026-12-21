package com.zurrtum.create.mixin;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessingTypeRegistry;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.BuiltinRegistryBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltinRegistryBuilder.class)
public class BuiltinRegistryBuilderMixin {
    @Inject(method = "freeze()V", at = @At("HEAD"))
    private void onInitialize(CallbackInfo ci) {
        if ((Object) this == BuiltInRegistries.BUILDER && !FabricLoader.getInstance().isModLoaded("fabric-api")) {
            Create.register();
        }
    }

    @Inject(method = "freeze()V", at = @At("TAIL"))
    private void afterFreeze(CallbackInfo ci) {
        if ((Object) this != BuiltInRegistries.BUILDER) {
            return;
        }
        ArmInteractionPointType.register();
        FanProcessingTypeRegistry.register();
    }
}
