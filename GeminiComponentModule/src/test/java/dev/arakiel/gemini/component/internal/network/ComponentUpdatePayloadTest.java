package dev.arakiel.gemini.component.internal.network;

import dev.arakiel.gemini.component.internal.base.UnknownComponentException;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentUpdatePayloadTest {
    private static final CustomPacketPayload.Type<ComponentUpdatePayload<Integer>> CHANNEL =
            ComponentUpdatePayload.id("test_entity_sync");
    private static final Identifier COMPONENT =
            Identifier.fromNamespaceAndPath("gemini_test", "missing_component");

    @Test
    void payloadRoundTripsTargetMetadataAndBody() {
        StreamCodec<RegistryFriendlyByteBuf, ComponentUpdatePayload<Integer>> codec =
                ComponentUpdatePayload.codec(CHANNEL, ByteBufCodecs.VAR_INT);
        RegistryFriendlyByteBuf body =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        body.writeInt(37);
        RegistryFriendlyByteBuf outer =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);

        try {
            codec.encode(outer, new ComponentUpdatePayload<>(CHANNEL, 42, true, COMPONENT, body));
            body.release();
            ComponentUpdatePayload<Integer> decoded = codec.decode(outer);
            try {
                assertSame(CHANNEL, decoded.id());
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
        RegistryFriendlyByteBuf body =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        ComponentUpdatePayload<Integer> payload =
                new ComponentUpdatePayload<>(CHANNEL, 1, true, COMPONENT, body);

        try {
            assertThrows(UnknownComponentException.class, payload::componentKey);
        } finally {
            body.release();
        }
    }

    @Test
    void bodyCodecCopiesBytesIntoAnIndependentBuffer() {
        RegistryFriendlyByteBuf source =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        source.writeInt(9);
        RegistryFriendlyByteBuf target =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);

        try {
            MorePacketCodecs.REG_BYTE_BUF.encode(target, source);
            RegistryFriendlyByteBuf decoded = MorePacketCodecs.REG_BYTE_BUF.decode(target);
            try {
                assertEquals(9, decoded.readInt());
            } finally {
                decoded.release();
            }
        } finally {
            source.release();
            target.release();
        }
    }
}
