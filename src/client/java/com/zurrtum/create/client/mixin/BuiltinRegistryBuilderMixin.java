package com.zurrtum.create.client.mixin;

import com.zurrtum.create.client.AllBlockEntityRenders;
import com.zurrtum.create.client.AllEntityRenders;
import com.zurrtum.create.client.AllModels;
import com.zurrtum.create.client.AllParticleTypes;
import com.zurrtum.create.client.flywheel.impl.DebugEntryFlw;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.registries.BuiltinRegistryBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltinRegistryBuilder.class)
public class BuiltinRegistryBuilderMixin {
    /**
     * The client registries freeze before mods are initialized, or after it when Fabric API is present.
     * Create's common content is registered by this point in both cases.
     */
    @Inject(method = "freeze()V", at = @At("HEAD"))
    private void registerClientContent(CallbackInfo ci) {
        if ((Object) this != BuiltInClientRegistries.BUILDER) {
            return;
        }
        AllModels.registerItemModels();
        AllEntityRenders.register();
        AllBlockEntityRenders.register();
        AllParticleTypes.register();
        DebugEntryFlw.register();
    }
}
