package com.zurrtum.create.client.mixin;

import com.zurrtum.create.client.Create;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.registries.BuiltinRegistryBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltinRegistryBuilder.class)
public class BuiltinRegistryBuilderMixin {
    @Inject(method = "freeze()V", at = @At("HEAD"))
    private void registerClientContent(CallbackInfo ci) {
        if ((Object) this == BuiltInClientRegistries.BUILDER && !com.zurrtum.create.Create.Lazy) {
            Create.registerRegistries();
        }
    }
}
