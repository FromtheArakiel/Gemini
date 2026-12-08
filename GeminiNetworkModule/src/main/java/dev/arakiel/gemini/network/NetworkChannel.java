package dev.arakiel.gemini.network;

import dev.arakiel.gemini.Gemini;
import dev.arakiel.gemini.network.internal.NetworkBundle;
import dev.arakiel.gemini.network.internal.NetworkManager;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class NetworkChannel {
    private final ResourceLocation id;
    private final Map<Class<?>, MessageType<?>> messageTypes = new HashMap<>();
    private final Map<String, MessageType<?>> messageTypesByPath = new HashMap<>();
    private final List<ClientRegistration<?>> clientRegistrations = new ArrayList<>();
    private volatile boolean required;
    private volatile boolean frozen;

    public NetworkChannel(ResourceLocation id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public ResourceLocation id() {
        return id;
    }

    public synchronized NetworkChannel required() {
        ensureOpen();
        this.required = true;
        return this;
    }

    public synchronized NetworkChannel optional() {
        ensureOpen();
        this.required = false;
        return this;
    }

    public boolean isRequired() {
        return required;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public synchronized <T> void registerClientbound(
            String path,
            Class<T> type,
            NetworkCodec<T> codec,
            Consumer<T> handler
    ) {
        MessageType<T> messageType = registration(path, type, codec);
        if (messageType.clientHandler != null) {
            throw new IllegalStateException("Clientbound message already registered: " + type.getName());
        }
        messageType.clientHandler = Objects.requireNonNull(handler, "handler");
        messageType.clientbound = true;
        clientRegistrations.add(new ClientRegistration<>(
                messageType.payloadId,
                messageType.codec,
                handler
        ));
    }

    public synchronized <T> void registerClientbound(
            Class<T> type,
            NetworkCodec<T> codec,
            Consumer<T> handler
    ) {
        registerClientbound(defaultPath(type), type, codec, handler);
    }

    public synchronized <T> void registerServerbound(
            String path,
            Class<T> type,
            NetworkCodec<T> codec,
            BiConsumer<T, ServerPlayer> handler
    ) {
        MessageType<T> messageType = registration(path, type, codec);
        if (messageType.serverHandler != null) {
            throw new IllegalStateException("Serverbound message already registered: " + type.getName());
        }
        messageType.serverHandler = Objects.requireNonNull(handler, "handler");
        messageType.serverbound = true;
        ServerPlayNetworking.registerGlobalReceiver(
                messageType.payloadId,
                (server, player, networkHandler, buffer, responseSender) -> {
                    try {
                        T message = decode(messageType.codec, buffer, messageType.payloadId);
                        server.execute(() -> invokeServerHandler(messageType, message, player));
                    } catch (RuntimeException exception) {
                        Gemini.LOGGER.error(
                                "Network handler failed for serverbound {} message {}",
                                messageType.path,
                                messageType.payloadId,
                                exception
                        );
                    }
                }
        );
    }

    public synchronized <T> void registerServerbound(
            Class<T> type,
            NetworkCodec<T> codec,
            BiConsumer<T, ServerPlayer> handler
    ) {
        registerServerbound(defaultPath(type), type, codec, handler);
    }

    public <T> void sendToServer(T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.SERVERBOUND, message.getClass());
        NetworkManager.sendToServer(this, type.payloadId, encode(type.codec, message));
    }

    public <T> void sendTo(ServerPlayer player, T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.CLIENTBOUND, message.getClass());
        NetworkManager.sendTo(player, this, type.payloadId, encode(type.codec, message));
    }

    public <T> void sendToAll(MinecraftServer server, T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.CLIENTBOUND, message.getClass());
        FriendlyByteBuf buffer = encode(type.codec, message);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NetworkManager.sendTo(player, this, type.payloadId, copy(buffer));
        }
        buffer.release();
    }

    public <T> void sendToAllExcept(MinecraftServer server, ServerPlayer excluded, T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.CLIENTBOUND, message.getClass());
        FriendlyByteBuf buffer = encode(type.codec, message);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player != excluded) {
                NetworkManager.sendTo(player, this, type.payloadId, copy(buffer));
            }
        }
        buffer.release();
    }

    public <T> void sendToPlayers(Iterable<ServerPlayer> players, T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.CLIENTBOUND, message.getClass());
        FriendlyByteBuf buffer = encode(type.codec, message);
        for (ServerPlayer player : players) {
            NetworkManager.sendTo(player, this, type.payloadId, copy(buffer));
        }
        buffer.release();
    }

    public <T> void sendToDimension(ServerLevel level, T message) {
        sendToPlayers(level.players(), message);
    }

    public <T> void sendToNear(ServerLevel level, Vec3 center, double radius, T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.CLIENTBOUND, message.getClass());
        validateRadius(radius);
        double radiusSqr = radius * radius;
        FriendlyByteBuf buffer = encode(type.codec, message);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= radiusSqr) {
                NetworkManager.sendTo(player, this, type.payloadId, copy(buffer));
            }
        }
        buffer.release();
    }

    public <T> void sendToNear(ServerLevel level, Entity center, double radius, T message) {
        sendToNear(level, center.position(), radius, message);
    }

    public <T> void sendToTracking(Entity entity, T message) {
        sendToTracking(entity, false, message);
    }

    public <T> void sendToTrackingAndSelf(Entity entity, T message) {
        sendToTracking(entity, true, message);
    }

    private <T> void sendToTracking(Entity entity, boolean includeSelf, T message) {
        MessageType<T> type = messageType(message);
        requireDirection(type.clientbound, type.serverbound, Direction.CLIENTBOUND, message.getClass());
        Set<ServerPlayer> players = new LinkedHashSet<>(PlayerLookup.tracking(entity));
        if (includeSelf && entity instanceof ServerPlayer player) {
            players.add(player);
        }
        FriendlyByteBuf buffer = encode(type.codec, message);
        for (ServerPlayer player : players) {
            NetworkManager.sendTo(player, this, type.payloadId, copy(buffer));
        }
        buffer.release();
    }

    public void sendBundleToServer(List<?> messages) {
        List<NetworkBundle.Entry> entries = encodeEntries(
                messages,
                RegistryAccess.EMPTY,
                Direction.SERVERBOUND
        );
        for (NetworkBundle bundle : NetworkBundle.partition(entries)) {
            NetworkManager.sendBundleToServer(this, bundle);
        }
    }

    public void sendBundle(ServerPlayer player, List<?> messages) {
        List<NetworkBundle.Entry> entries = encodeEntries(
                messages,
                player.serverLevel().registryAccess(),
                Direction.CLIENTBOUND
        );
        for (NetworkBundle bundle : NetworkBundle.partition(entries)) {
            NetworkManager.sendBundle(player, this, bundle);
        }
    }

    public void sendBundleToAll(MinecraftServer server, List<?> messages) {
        sendBundlesToPlayers(server.getPlayerList().getPlayers(), messages, server.registryAccess());
    }

    public void sendBundleToAllExcept(MinecraftServer server, ServerPlayer excluded, List<?> messages) {
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player != excluded) {
                players.add(player);
            }
        }
        sendBundlesToPlayers(players, messages, server.registryAccess());
    }

    public void sendBundleToPlayers(
            Collection<ServerPlayer> players,
            List<?> messages,
            RegistryAccess access
    ) {
        sendBundlesToPlayers(players, messages, access);
    }

    public void sendBundleToDimension(ServerLevel level, List<?> messages) {
        sendBundlesToPlayers(level.players(), messages, level.registryAccess());
    }

    public void sendBundleToNear(ServerLevel level, Vec3 center, double radius, List<?> messages) {
        validateRadius(radius);
        double radiusSqr = radius * radius;
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= radiusSqr) {
                players.add(player);
            }
        }
        sendBundlesToPlayers(players, messages, level.registryAccess());
    }

    public void sendBundleToTracking(Entity entity, List<?> messages) {
        sendBundleToTracking(entity, false, messages);
    }

    public void sendBundleToTrackingAndSelf(Entity entity, List<?> messages) {
        sendBundleToTracking(entity, true, messages);
    }

    private void sendBundleToTracking(Entity entity, boolean includeSelf, List<?> messages) {
        Set<ServerPlayer> players = new LinkedHashSet<>(PlayerLookup.tracking(entity));
        if (includeSelf && entity instanceof ServerPlayer player) {
            players.add(player);
        }
        sendBundlesToPlayers(players, messages, entity.level().registryAccess());
    }

    private void sendBundlesToPlayers(
            Collection<ServerPlayer> players,
            List<?> messages,
            RegistryAccess access
    ) {
        List<NetworkBundle.Entry> entries = encodeEntries(messages, access, Direction.CLIENTBOUND);
        List<NetworkBundle> bundles = NetworkBundle.partition(entries);
        for (ServerPlayer player : players) {
            for (NetworkBundle bundle : bundles) {
                NetworkManager.sendBundle(player, this, bundle);
            }
        }
    }

    List<NetworkBundle.Entry> encodeEntries(List<?> messages, RegistryAccess access, Direction direction) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(access, "access");
        List<NetworkBundle.Entry> entries = new ArrayList<>(messages.size());
        for (Object message : messages) {
            MessageType<Object> type = messageType(Objects.requireNonNull(message, "message").getClass());
            requireDirection(type.clientbound, type.serverbound, direction, message.getClass());
            FriendlyByteBuf buffer = encode(type.codec, message);
            try {
                byte[] data = new byte[buffer.readableBytes()];
                buffer.readBytes(data);
                entries.add(new NetworkBundle.Entry(id, type.path, data));
            } finally {
                buffer.release();
            }
        }
        return entries;
    }

    public List<ClientRegistration<?>> clientRegistrations() {
        return List.copyOf(clientRegistrations);
    }

    public ResourceLocation payloadType(Class<?> messageClass) {
        return messageType(messageClass).payloadId;
    }

    public boolean isClientbound(Class<?> messageClass) {
        return messageType(messageClass).clientbound;
    }

    public boolean isServerbound(Class<?> messageClass) {
        return messageType(messageClass).serverbound;
    }

    public boolean canSendTo(ServerPlayer player, Class<?> messageClass) {
        MessageType<?> type = messageType(messageClass);
        return type.clientbound && NetworkManager.canSendTo(player, this, type.payloadId);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void dispatchServerbound(String path, byte[] data, ServerPlayer sender, RegistryAccess access) {
        MessageType<?> type = messageTypesByPath.get(path);
        if (type == null || type.serverHandler == null || !type.serverbound) {
            throw new IllegalArgumentException("No serverbound handler for " + id + "/" + path);
        }
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        Object message;
        try {
            message = ((NetworkCodec) type.codec).decode(buffer);
            ensureFullyRead(buffer, id, path);
        } finally {
            buffer.release();
        }
        ((BiConsumer) type.serverHandler).accept(message, sender);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void dispatchClientbound(String path, byte[] data, RegistryAccess access) {
        MessageType<?> type = messageTypesByPath.get(path);
        if (type == null || type.clientHandler == null || !type.clientbound) {
            throw new IllegalArgumentException("No clientbound handler for " + id + "/" + path);
        }
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        Object message;
        try {
            message = ((NetworkCodec) type.codec).decode(buffer);
            ensureFullyRead(buffer, id, path);
        } finally {
            buffer.release();
        }
        ((Consumer) type.clientHandler).accept(message);
    }

    public synchronized void freeze() {
        frozen = true;
    }

    private static <T> FriendlyByteBuf encode(NetworkCodec<T> codec, T message) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codec.encode(buffer, message);
            return buffer;
        } catch (RuntimeException exception) {
            buffer.release();
            throw exception;
        }
    }

    private static FriendlyByteBuf copy(FriendlyByteBuf buffer) {
        return new FriendlyByteBuf(buffer.copy());
    }

    private static <T> T decode(
            NetworkCodec<T> codec,
            FriendlyByteBuf buffer,
            ResourceLocation channel
    ) {
        T message = codec.decode(buffer);
        ensureFullyRead(buffer, channel, "payload");
        return message;
    }

    private static void ensureFullyRead(
            FriendlyByteBuf buffer,
            ResourceLocation channel,
            String path
    ) {
        if (buffer.isReadable()) {
            throw new IllegalArgumentException(
                    "Trailing bytes for " + channel + "/" + path + ": " + buffer.readableBytes()
            );
        }
    }

    @SuppressWarnings("unchecked")
    private synchronized <T> MessageType<T> registration(
            String path,
            Class<T> type,
            NetworkCodec<T> codec
    ) {
        ensureOpen();
        validateMessagePath(path);
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(codec, "codec");
        MessageType<?> existing = messageTypes.get(type);
        if (existing != null) {
            if (!existing.path.equals(path)) {
                throw new IllegalStateException("Message registered under a different path: " + type.getName());
            }
            return (MessageType<T>) existing;
        }
        MessageType<?> existingPath = messageTypesByPath.get(path);
        if (existingPath != null) {
            throw new IllegalStateException("Message path already registered: " + path);
        }
        ResourceLocation payloadId = new ResourceLocation(
                id.getNamespace(),
                id.getPath() + "/" + path
        );
        MessageType<T> created = new MessageType<>(path, codec, payloadId);
        messageTypes.put(type, created);
        messageTypesByPath.put(path, created);
        return created;
    }

    @SuppressWarnings("unchecked")
    private <T> MessageType<T> messageType(T message) {
        Objects.requireNonNull(message, "message");
        return messageType(message.getClass());
    }

    @SuppressWarnings("unchecked")
    private <T> MessageType<T> messageType(Class<?> messageClass) {
        Objects.requireNonNull(messageClass, "messageClass");
        MessageType<?> type = messageTypes.get(messageClass);
        if (type == null) {
            throw new IllegalArgumentException("Unregistered message type: " + messageClass.getName());
        }
        return (MessageType<T>) type;
    }

    private void ensureOpen() {
        if (frozen) {
            throw new IllegalStateException("Channel registrations are frozen: " + id);
        }
    }

    static String defaultPath(Class<?> type) {
        String simpleName = type.getSimpleName();
        if (simpleName.isEmpty()) {
            simpleName = type.getName();
        }
        StringBuilder result = new StringBuilder(simpleName.length() + 4);
        for (int i = 0; i < simpleName.length(); i++) {
            char character = simpleName.charAt(i);
            if (Character.isUpperCase(character)) {
                if (i > 0 && !result.isEmpty() && result.charAt(result.length() - 1) != '_') {
                    result.append('_');
                }
                result.append(Character.toLowerCase(character));
            } else if (Character.isLetterOrDigit(character)
                    || character == '_' || character == '-' || character == '.') {
                result.append(Character.toLowerCase(character));
            } else if (!result.isEmpty() && result.charAt(result.length() - 1) != '_') {
                result.append('_');
            }
        }
        if (result.isEmpty()) {
            return "message";
        }
        if (result.length() > 64) {
            result.setLength(64);
        }
        if (result.charAt(0) == '_' || result.charAt(0) == '-') {
            result.insert(0, 'm');
        }
        return result.toString();
    }

    static void validateMessagePath(String path) {
        Objects.requireNonNull(path, "path");
        if (path.isBlank() || path.length() > 64) {
            throw new IllegalArgumentException("Invalid message path: " + path);
        }
        for (int i = 0; i < path.length(); i++) {
            char character = path.charAt(i);
            boolean valid = character >= 'a' && character <= 'z'
                    || character >= '0' && character <= '9'
                    || character == '_' || character == '-' || character == '.';
            if (!valid) {
                throw new IllegalArgumentException("Invalid message path: " + path);
            }
        }
    }

    static void requireDirection(
            boolean clientbound,
            boolean serverbound,
            Direction expected,
            Class<?> type
    ) {
        boolean registered = expected == Direction.CLIENTBOUND ? clientbound : serverbound;
        if (!registered) {
            throw new IllegalStateException(
                    "Message is not registered as " + expected.name().toLowerCase() + ": " + type.getName()
            );
        }
    }

    private static void validateRadius(double radius) {
        if (radius < 0.0D || Double.isNaN(radius)) {
            throw new IllegalArgumentException("Radius must be non-negative: " + radius);
        }
    }

    private static <T> void invokeServerHandler(
            MessageType<T> type,
            T message,
            ServerPlayer player
    ) {
        try {
            type.serverHandler.accept(message, player);
        } catch (RuntimeException exception) {
            Gemini.LOGGER.error(
                    "Network handler failed for serverbound {} message {}",
                    type.path,
                    type.payloadId,
                    exception
            );
        }
    }

    enum Direction {
        CLIENTBOUND,
        SERVERBOUND
    }

    private static final class MessageType<T> {
        private final String path;
        private final NetworkCodec<T> codec;
        private final ResourceLocation payloadId;
        private Consumer<T> clientHandler;
        private BiConsumer<T, ServerPlayer> serverHandler;
        private boolean clientbound;
        private boolean serverbound;

        private MessageType(String path, NetworkCodec<T> codec, ResourceLocation payloadId) {
            this.path = path;
            this.codec = codec;
            this.payloadId = payloadId;
        }
    }

    public record MessagePayload<T>(ResourceLocation payloadType, T message) {
    }

    public record ClientRegistration<T>(
            ResourceLocation payloadType,
            NetworkCodec<T> codec,
            Consumer<T> handler
    ) {
    }
}
