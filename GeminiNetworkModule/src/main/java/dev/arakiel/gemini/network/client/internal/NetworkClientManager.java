package dev.arakiel.gemini.network.client.internal;

import dev.arakiel.gemini.Gemini;
import dev.arakiel.gemini.network.NetworkChannel;
import dev.arakiel.gemini.network.NetworkCodec;
import dev.arakiel.gemini.network.internal.NetworkBundle;
import dev.arakiel.gemini.network.internal.NetworkHandshake;
import dev.arakiel.gemini.network.internal.NetworkManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Consumer;

public final class NetworkClientManager {
    private NetworkClientManager() {
    }

    public static void init() {
        NetworkManager.setClientSender(ClientPlayNetworking::send);
        NetworkManager.setClientTransportCheck(ClientPlayNetworking::canSend);
        NetworkManager.setClientRegistryAccess(() -> Minecraft.getInstance().level == null
                ? RegistryAccess.EMPTY
                : Minecraft.getInstance().level.registryAccess());
        for (NetworkChannel channel : NetworkManager.channels()) {
            for (NetworkChannel.ClientRegistration<?> registration : channel.clientRegistrations()) {
                registerUnchecked(registration);
            }
        }
        ClientPlayNetworking.registerGlobalReceiver(
                NetworkHandshake.RESPONSE_CHANNEL,
                (client, handler, buffer, responseSender) -> {
                    try {
                        NetworkHandshake.ResponsePayload response =
                                NetworkHandshake.ResponsePayload.CODEC.decode(buffer);
                        requireFullyRead(buffer, NetworkHandshake.RESPONSE_CHANNEL);
                        client.execute(() -> {
                            NetworkHandshake.Negotiation negotiation =
                                    NetworkManager.applyClientHandshake(response.data());
                            if (negotiation.accepted()) {
                                return;
                            }
                            Gemini.LOGGER.error(
                                    "Gemini network negotiation failed: {}",
                                    negotiation.message()
                            );
                            ClientPacketListener connection = client.getConnection();
                            if (connection != null) {
                                connection.getConnection().disconnect(Component.literal(
                                        "Gemini network mismatch: " + negotiation.message()
                                ));
                            }
                        });
                    } catch (RuntimeException exception) {
                        Gemini.LOGGER.error(
                                "Failed to process Gemini network handshake response",
                                exception
                        );
                    }
                }
        );
        ClientPlayNetworking.registerGlobalReceiver(
                NetworkBundle.CHANNEL,
                (client, handler, buffer, responseSender) -> {
                    try {
                        NetworkBundle bundle = NetworkBundle.CODEC.decode(buffer);
                        requireFullyRead(buffer, NetworkBundle.CHANNEL);
                        client.execute(() -> NetworkManager.dispatchClientBundle(bundle));
                    } catch (RuntimeException exception) {
                        Gemini.LOGGER.error("Failed to process Gemini network bundle", exception);
                    }
                }
        );
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            List<NetworkChannel> channels = List.copyOf(NetworkManager.channels());
            List<ResourceLocation> channelIds = channels.stream()
                    .map(NetworkChannel::id)
                    .toList();
            List<ResourceLocation> requiredChannels = channels.stream()
                    .filter(NetworkChannel::isRequired)
                    .map(NetworkChannel::id)
                    .toList();
            NetworkManager.resetClientHandshake();
            NetworkManager.lockRegistrations();
            NetworkManager.sendHandshakeToServer(new NetworkHandshake.HelloPayload(
                    new NetworkHandshake.ClientHello(
                            NetworkHandshake.PROTOCOL_VERSION,
                            channelIds,
                            requiredChannels
                    )
            ));
        });
        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> NetworkManager.resetClientHandshake()
        );
    }

    public static boolean canSendToServer(NetworkChannel channel, Class<?> messageClass) {
        return NetworkManager.canSendToServer(channel)
                && channel.isServerbound(messageClass)
                && ClientPlayNetworking.canSend(channel.payloadType(messageClass));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void registerUnchecked(NetworkChannel.ClientRegistration<?> registration) {
        ClientPlayNetworking.registerGlobalReceiver(
                registration.payloadType(),
                (client, handler, buffer, responseSender) -> {
                    try {
                        NetworkCodec codec = registration.codec();
                        Object message = codec.decode(buffer);
                        requireFullyRead(buffer, registration.payloadType());
                        client.execute(() -> {
                            try {
                                ((Consumer) registration.handler()).accept(message);
                            } catch (RuntimeException exception) {
                                Gemini.LOGGER.error(
                                        "Network handler failed for clientbound message {}",
                                        registration.payloadType(),
                                        exception
                                );
                            }
                        });
                    } catch (RuntimeException exception) {
                        Gemini.LOGGER.error(
                                "Failed to decode clientbound message {}",
                                registration.payloadType(),
                                exception
                        );
                    }
                }
        );
    }

    private static void requireFullyRead(FriendlyByteBuf buffer, ResourceLocation channel) {
        if (buffer.isReadable()) {
            throw new IllegalArgumentException(
                    "Trailing bytes for " + channel + ": " + buffer.readableBytes()
            );
        }
    }
}
