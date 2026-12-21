package com.zurrtum.create.client.mixin;

import com.zurrtum.create.client.catnip.render.CustomRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderType.class)
public class RenderTypeMixin implements CustomRenderType {
    @Unique
    private boolean priority;

    @Override
    public boolean create$isPriority() {
        return priority;
    }

    @Override
    public void create$markPriority() {
        priority = true;
    }
}
