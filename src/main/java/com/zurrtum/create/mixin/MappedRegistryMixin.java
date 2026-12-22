package com.zurrtum.create.mixin;

import com.zurrtum.create.impl.registry.TagUpdates;
import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MappedRegistry.class)
public class MappedRegistryMixin {
    @Inject(method = "refreshTagsInHolders()V", at = @At("TAIL"))
    private void onTagsChanged(CallbackInfo ci) {
        TagUpdates.changed();
    }
}
