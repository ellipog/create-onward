package com.zurrtum.create.infrastructure.packet;

import com.google.common.collect.ImmutableMap;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.IdDispatchCodec.DontDecorateException;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.BundlerInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.SimpleUnboundProtocol;
import net.minecraft.network.protocol.UnboundProtocol;
import net.minecraft.network.protocol.common.CommonPacketTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.function.Function;

/**
 * A vanilla protocol that carries the mod's packets as custom payloads, each on the channel named after its type.
 * A server without the mod can then read and send them, and vanilla's packets keep their numbers.
 */
public record PayloadProtocol<L extends PacketListener>(
    ConnectionProtocol id, PacketFlow flow, StreamCodec<ByteBuf, Packet<? super L>> codec, @Nullable BundlerInfo bundlerInfo
) implements ProtocolInfo<L> {
    public static <L extends PacketListener, B extends ByteBuf> SimpleUnboundProtocol<L, B> of(
        SimpleUnboundProtocol<L, B> vanilla,
        Map<? extends PacketType<?>, ? extends StreamCodec<?, ?>> packets
    ) {
        return new SimpleUnboundProtocol<>() {
            @Override
            public ProtocolInfo<L> bind(Function<ByteBuf, B> contextWrapper) {
                return wrap(vanilla.bind(contextWrapper), vanilla.details(), contextWrapper, packets);
            }

            @Override
            public Details details() {
                return vanilla.details();
            }
        };
    }

    public static <L extends PacketListener, B extends ByteBuf, C> UnboundProtocol<L, B, C> of(
        UnboundProtocol<L, B, C> vanilla,
        Map<? extends PacketType<?>, ? extends StreamCodec<?, ?>> packets
    ) {
        return new UnboundProtocol<>() {
            @Override
            public ProtocolInfo<L> bind(Function<ByteBuf, B> contextWrapper, C context) {
                return wrap(vanilla.bind(contextWrapper, context), vanilla.details(), contextWrapper, packets);
            }

            @Override
            public Details details() {
                return vanilla.details();
            }
        };
    }

    private static <L extends PacketListener, B extends ByteBuf> ProtocolInfo<L> wrap(
        ProtocolInfo<L> vanilla,
        Details details,
        Function<ByteBuf, B> contextWrapper,
        Map<? extends PacketType<?>, ? extends StreamCodec<?, ?>> packets
    ) {
        PacketType<?> payload = vanilla.flow() == PacketFlow.CLIENTBOUND ? CommonPacketTypes.CLIENTBOUND_CUSTOM_PAYLOAD :
            CommonPacketTypes.SERVERBOUND_CUSTOM_PAYLOAD;
        int[] payloadId = {-1};
        details.listPackets((type, id) -> {
            if (type.equals(payload)) {
                payloadId[0] = id;
            }
        });
        if (payloadId[0] == -1) {
            throw new IllegalStateException(vanilla.id() + " has no custom payload packet");
        }
        ImmutableMap.Builder<Identifier, StreamCodec<?, ?>> channels = ImmutableMap.builder();
        // A payload on one of vanilla's channels is only sent: reading it is left to the game and other mods
        packets.forEach((type, codec) -> {
            if (!type.id().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
                channels.put(type.id(), codec);
            }
        });
        return new PayloadProtocol<>(
            vanilla.id(),
            vanilla.flow(),
            new PayloadCodec<>(payloadId[0], Map.copyOf(packets), channels.build(), contextWrapper, vanilla.codec()),
            vanilla.bundlerInfo()
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private record PayloadCodec<L extends PacketListener, B extends ByteBuf>(
        int payloadId,
        Map<PacketType<?>, StreamCodec<?, ?>> types,
        Map<Identifier, StreamCodec<?, ?>> channels,
        Function<ByteBuf, B> contextWrapper,
        StreamCodec<ByteBuf, Packet<? super L>> vanilla
    ) implements StreamCodec<ByteBuf, Packet<? super L>> {
        @Override
        public Packet<? super L> decode(ByteBuf input) {
            int start = input.readerIndex();
            if (VarInt.read(input) == payloadId) {
                Identifier channel = Identifier.STREAM_CODEC.decode(input);
                StreamCodec codec = channels.get(channel);
                if (codec != null) {
                    try {
                        return (Packet<? super L>) codec.decode(contextWrapper.apply(input));
                    } catch (Exception e) {
                        if (e instanceof DontDecorateException) {
                            throw e;
                        }
                        throw new DecoderException("Failed to decode payload '" + channel + "'", e);
                    }
                }
            }
            input.readerIndex(start);
            return vanilla.decode(input);
        }

        @Override
        public void encode(ByteBuf output, Packet<? super L> packet) {
            PacketType<?> type = packet.type();
            StreamCodec codec = types.get(type);
            if (codec == null) {
                vanilla.encode(output, packet);
                return;
            }
            VarInt.write(output, payloadId);
            Identifier.STREAM_CODEC.encode(output, type.id());
            try {
                codec.encode(contextWrapper.apply(output), packet);
            } catch (Exception e) {
                if (e instanceof DontDecorateException) {
                    throw e;
                }
                throw new EncoderException("Failed to encode payload '" + type.id() + "'", e);
            }
        }
    }
}
