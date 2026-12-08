package dev.arakiel.gemini.network;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

public interface NetworkCodec<T> {
    void encode(FriendlyByteBuf buffer, T value);

    T decode(FriendlyByteBuf buffer);

    static <T> NetworkCodec<T> of(
            BiConsumer<FriendlyByteBuf, T> encoder,
            Function<FriendlyByteBuf, T> decoder
    ) {
        Objects.requireNonNull(encoder, "encoder");
        Objects.requireNonNull(decoder, "decoder");
        return new NetworkCodec<>() {
            @Override
            public void encode(FriendlyByteBuf buffer, T value) {
                encoder.accept(buffer, value);
            }

            @Override
            public T decode(FriendlyByteBuf buffer) {
                return decoder.apply(buffer);
            }
        };
    }
}
