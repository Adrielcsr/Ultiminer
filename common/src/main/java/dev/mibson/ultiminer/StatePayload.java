package dev.mibson.ultiminer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Cliente -> servidor: estado atual do ultimine do jogador
 * (tecla segurada, modo, lado do bloco mirado e tamanho da área personalizada).
 */
public record StatePayload(boolean active, int mode, int face, int width, int height, int depth)
        implements CustomPacketPayload {

    public static final Type<StatePayload> TYPE = new Type<>(Ultiminer.id("state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.active);
                buf.writeVarInt(p.mode);
                buf.writeVarInt(p.face);
                buf.writeVarInt(p.width);
                buf.writeVarInt(p.height);
                buf.writeVarInt(p.depth);
            },
            buf -> new StatePayload(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
