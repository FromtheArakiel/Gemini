package dev.arakiel.gemini.component.internal.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentUpdatePayloadTest {
    private static final ResourceLocation CHANNEL =
            new ResourceLocation("gemini_test", "entity_sync");
    private static final ResourceLocation COMPONENT =
            new ResourceLocation("gemini_test", "missing_component");

    @Test
    void payloadRoundTripsTargetMetadataAndBody() {
        ComponentPacketCodec<ComponentUpdatePayload<Integer>> codec =
                ComponentUpdatePayload.codec(CHANNEL, MorePacketCodecs.VAR_INT);
        FriendlyByteBuf body = new FriendlyByteBuf(Unpooled.buffer());
        body.writeInt(37);
        FriendlyByteBuf outer = new FriendlyByteBuf(Unpooled.buffer());

        try {
            codec.encode(outer, new ComponentUpdatePayload<>(CHANNEL, 42, true, COMPONENT, body));
            body.release();
            ComponentUpdatePayload<Integer> decoded = codec.decode(outer);
            try {
                assertEquals(CHANNEL, decoded.id());
                assertEquals(42, decoded.targetData());
                assertTrue(decoded.required());
                assertEquals(COMPONENT, decoded.componentKeyId());
                assertEquals(37, decoded.buf().readInt());
            } finally {
                decoded.buf().release();
            }
        } finally {
            outer.release();
        }
    }

    @Test
    void requiredUnknownComponentFailsFast() {
        FriendlyByteBuf body = new FriendlyByteBuf(Unpooled.buffer());
        ComponentUpdatePayload<Integer> payload =
                new ComponentUpdatePayload<>(CHANNEL, 1, true, COMPONENT, body);

        try {
            assertThrows(RuntimeException.class, payload::componentKey);
        } finally {
            body.release();
        }
    }

    @Test
    void oversizedDeclaredBodyIsRejected() {
        ComponentPacketCodec<ComponentUpdatePayload<Integer>> codec =
                ComponentUpdatePayload.codec(CHANNEL, MorePacketCodecs.VAR_INT);
        FriendlyByteBuf body = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf outer = new FriendlyByteBuf(Unpooled.buffer());

        try {
            outer.writeVarInt(1);
            outer.writeBoolean(false);
            outer.writeResourceLocation(COMPONENT);
            outer.writeVarInt(1_048_577);
            outer.readerIndex(0);
            assertThrows(IllegalArgumentException.class, () -> codec.decode(outer));
        } finally {
            body.release();
            outer.release();
        }
    }
}
