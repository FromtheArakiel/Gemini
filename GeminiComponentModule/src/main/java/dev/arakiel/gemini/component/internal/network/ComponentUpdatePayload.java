package dev.arakiel.gemini.component.internal.network;

import dev.arakiel.gemini.component.ComponentKey;
import dev.arakiel.gemini.component.ComponentRegistry;
import dev.arakiel.gemini.component.internal.base.UnknownComponentException;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public record ComponentUpdatePayload<T>(
        ResourceLocation id,
        T targetData,
        boolean required,
        ResourceLocation componentKeyId,
        FriendlyByteBuf buf
) {
    private static final int MAX_SYNC_DATA_SIZE = 1_048_576;
    private static final Map<ResourceLocation, ComponentPacketCodec<?>> CODECS = new ConcurrentHashMap<>();

    public static <T> ResourceLocation id(String path) {
        return new ResourceLocation("gemini", path);
    }

    public static <T> void register(ResourceLocation id, ComponentPacketCodec<T> targetDataCodec) {
        CODECS.put(id, targetDataCodec);
    }

    public static <T> ComponentPacketCodec<ComponentUpdatePayload<T>> codec(
            ResourceLocation id,
            ComponentPacketCodec<T> targetDataCodec
    ) {
        return ComponentPacketCodec.of(
                (buffer, payload) -> {
                    targetDataCodec.encode(buffer, payload.targetData());
                    buffer.writeBoolean(payload.required());
                    buffer.writeResourceLocation(payload.componentKeyId());
                    buffer.writeVarInt(payload.buf().readableBytes());
                    buffer.writeBytes(payload.buf());
                },
                buffer -> {
                    T targetData = targetDataCodec.decode(buffer);
                    boolean required = buffer.readBoolean();
                    ResourceLocation componentKeyId = buffer.readResourceLocation();
                    int length = buffer.readVarInt();
                    if (length < 0 || length > MAX_SYNC_DATA_SIZE) {
                        throw new IllegalArgumentException("Invalid component sync payload size: " + length);
                    }
                    byte[] data = new byte[length];
                    buffer.readBytes(data);
                    return new ComponentUpdatePayload<>(
                            id,
                            targetData,
                            required,
                            componentKeyId,
                            new FriendlyByteBuf(Unpooled.wrappedBuffer(data))
                    );
                }
        );
    }

    public static void send(ServerPlayer player, ComponentUpdatePayload<?> payload) {
        FriendlyByteBuf outer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codecFor(payload.id()).encode(outer, payload);
            if (!ServerPlayNetworking.canSend(player, payload.id())) {
                throw new IllegalStateException("Client cannot receive component channel " + payload.id());
            }
            ServerPlayNetworking.send(player, payload.id(), outer);
        } catch (RuntimeException exception) {
            outer.release();
            throw exception;
        } finally {
            payload.buf().release();
        }
    }

    public static void sendToServer(ComponentUpdatePayload<?> payload) {
        FriendlyByteBuf outer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codecFor(payload.id()).encode(outer, payload);
            if (!ClientPlayNetworking.canSend(payload.id())) {
                throw new IllegalStateException("Server cannot receive component channel " + payload.id());
            }
            ClientPlayNetworking.send(payload.id(), outer);
        } catch (RuntimeException exception) {
            outer.release();
            throw exception;
        } finally {
            payload.buf().release();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static <T> ComponentUpdatePayload<T> decode(ResourceLocation id, FriendlyByteBuf buffer) {
        ComponentPacketCodec codec = codecFor(id);
        return (ComponentUpdatePayload<T>) codec.decode(buffer);
    }

    public Optional<ComponentKey<?>> componentKey() {
        ComponentKey<?> key = ComponentRegistry.get(this.componentKeyId());
        if (key == null && this.required()) {
            throw new UnknownComponentException("Unknown component " + this.componentKeyId());
        }
        return Optional.ofNullable(key);
    }

    public ResourceLocation type() {
        return this.id;
    }

    @SuppressWarnings("unchecked")
    private static ComponentPacketCodec<ComponentUpdatePayload<?>> codecFor(ResourceLocation id) {
        ComponentPacketCodec<?> targetCodec = CODECS.get(id);
        if (targetCodec == null) {
            throw new IllegalStateException("Component channel is not registered: " + id);
        }
        return (ComponentPacketCodec<ComponentUpdatePayload<?>>) (ComponentPacketCodec<?>) codec(id, targetCodec);
    }
}
