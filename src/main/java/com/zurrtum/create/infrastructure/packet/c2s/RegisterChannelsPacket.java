package com.zurrtum.create.infrastructure.packet.c2s;

import com.zurrtum.create.AllPackets;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Tells a server which channels the client listens on, in the form plugins and other mods use. Only sent, never read.
 */
public record RegisterChannelsPacket(List<Identifier> channels) implements Packet<ServerConfigurationPacketListener> {
    public static final StreamCodec<ByteBuf, RegisterChannelsPacket> CODEC = StreamCodec.of(
        (buffer, packet) -> buffer.writeCharSequence(
            packet.channels.stream().map(Identifier::toString).collect(Collectors.joining("\0")),
            StandardCharsets.US_ASCII
        ), buffer -> {
            throw new UnsupportedOperationException();
        }
    );

    public static RegisterChannelsPacket create() {
        return new RegisterChannelsPacket(Stream.concat(
            AllPackets.S2C.keySet().stream(),
            AllPackets.S2C_CONFIG.keySet().stream()
        ).<Identifier>map(PacketType::id).toList());
    }

    @Override
    public PacketType<RegisterChannelsPacket> type() {
        return AllPackets.REGISTER_CHANNELS;
    }

    @Override
    public void handle(ServerConfigurationPacketListener listener) {
    }
}
