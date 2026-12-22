package com.zurrtum.create.client.mixin;

import com.zurrtum.create.infrastructure.packet.c2s.RegisterChannelsPacket;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientHandshakePacketListenerImpl.class)
public class ClientHandshakePacketListenerImplMixin {
    @Shadow
    @Final
    private Connection connection;

    @Inject(method = "handleLoginFinished", at = @At("TAIL"))
    private void registerChannels(ClientboundLoginFinishedPacket packet, CallbackInfo ci) {
        connection.send(RegisterChannelsPacket.create());
    }
}
