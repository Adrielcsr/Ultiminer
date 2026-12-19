package dev.mibson.ultiminer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Cliente -> servidor: estado atual do ultimine do jogador
 * (tecla ativa, modo, lado do bloco mirado e opções do modo personalizado).
 */
public record StatePayload(boolean active, int mode, int face, int width, int height, int length,
                           int shape, int filter) implements CustomPacketPayload {

    public static final Type<StatePayload> TYPE = new Type<>(Ultiminer.id("state_v2"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.active);
                buf.writeVarInt(p.mode);
                buf.writeVarInt(p.face);
                buf.writeVarInt(p.width);
                buf.writeVarInt(p.height);
                buf.writeVarInt(p.length);
                buf.writeVarInt(p.shape);
                buf.writeVarInt(p.filter);
            },
            buf -> new StatePayload(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
