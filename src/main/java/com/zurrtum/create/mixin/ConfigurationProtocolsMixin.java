package com.zurrtum.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.AllPackets;
import com.zurrtum.create.infrastructure.packet.PayloadProtocol;
import com.zurrtum.create.infrastructure.packet.c2s.RegisterChannelsPacket;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.ProtocolInfoBuilder;
import net.minecraft.network.protocol.SimpleUnboundProtocol;
import net.minecraft.network.protocol.configuration.ClientConfigurationPacketListener;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.function.Consumer;

@Mixin(ConfigurationProtocols.class)
public class ConfigurationProtocolsMixin {
    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/ProtocolInfoBuilder;clientboundProtocol(Lnet/minecraft/network/ConnectionProtocol;Ljava/util/function/Consumer;)Lnet/minecraft/network/protocol/SimpleUnboundProtocol;"))
    private static SimpleUnboundProtocol<ClientConfigurationPacketListener, FriendlyByteBuf> addS2CPayloads(
        ConnectionProtocol type,
        Consumer<ProtocolInfoBuilder<ClientConfigurationPacketListener, FriendlyByteBuf, Unit>> registrar,
        Operation<SimpleUnboundProtocol<ClientConfigurationPacketListener, FriendlyByteBuf>> original
    ) {
        return PayloadProtocol.of(original.call(type, registrar), AllPackets.S2C_CONFIG);
    }

    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/ProtocolInfoBuilder;serverboundProtocol(Lnet/minecraft/network/ConnectionProtocol;Ljava/util/function/Consumer;)Lnet/minecraft/network/protocol/SimpleUnboundProtocol;"))
    private static SimpleUnboundProtocol<ServerConfigurationPacketListener, FriendlyByteBuf> addC2SPayloads(
        ConnectionProtocol type,
        Consumer<ProtocolInfoBuilder<ServerConfigurationPacketListener, FriendlyByteBuf, Unit>> registrar,
        Operation<SimpleUnboundProtocol<ServerConfigurationPacketListener, FriendlyByteBuf>> original
    ) {
        return PayloadProtocol.of(
            original.call(type, registrar),
            Map.of(AllPackets.REGISTER_CHANNELS, RegisterChannelsPacket.CODEC)
        );
    }
}
