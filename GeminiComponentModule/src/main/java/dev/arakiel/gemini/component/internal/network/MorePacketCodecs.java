package dev.arakiel.gemini.component.internal.network;

import com.mojang.datafixers.util.Unit;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.ChunkPos;

public final class MorePacketCodecs {
    public static final ComponentPacketCodec<Unit> EMPTY = ComponentPacketCodec.of(
            (buffer, value) -> {
            },
            buffer -> Unit.INSTANCE
    );

    public static final ComponentPacketCodec<Integer> VAR_INT = ComponentPacketCodec.of(
            FriendlyByteBuf::writeVarInt,
            FriendlyByteBuf::readVarInt
    );

    public static final ComponentPacketCodec<FriendlyByteBuf> REG_BYTE_BUF = ComponentPacketCodec.of(
            (buffer, value) -> {
                buffer.writeVarInt(value.readableBytes());
                buffer.writeBytes(value);
            },
            buffer -> {
                int readableBytes = buffer.readVarInt();
                FriendlyByteBuf copy = new FriendlyByteBuf(Unpooled.buffer(readableBytes, readableBytes));
                buffer.readBytes(copy, readableBytes);
                return copy;
            }
    );

    public static final ComponentPacketCodec<ChunkPos> CHUNKPOS = ComponentPacketCodec.of(
            FriendlyByteBuf::writeChunkPos,
            FriendlyByteBuf::readChunkPos
    );

    private MorePacketCodecs() {
    }
}
