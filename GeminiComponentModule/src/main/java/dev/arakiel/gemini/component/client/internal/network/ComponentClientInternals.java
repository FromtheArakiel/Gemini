package dev.arakiel.gemini.component.client.internal.network;

import dev.arakiel.gemini.component.Component;
import dev.arakiel.gemini.component.ComponentSync;
import dev.arakiel.gemini.component.internal.base.ComponentsInternals;
import dev.arakiel.gemini.component.internal.base.UnknownComponentException;
import dev.arakiel.gemini.component.internal.network.ComponentUpdatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.function.BiFunction;

public final class ComponentClientInternals {
    private ComponentClientInternals() {
    }

    public static void registerComponentSync(
            ResourceLocation packetId,
            BiFunction<ComponentUpdatePayload<Integer>, Minecraft, Optional<? extends dev.arakiel.gemini.component.Component>> getter
    ) {
        ClientPlayNetworking.registerGlobalReceiver(
                packetId,
                (client, handler, buffer, sender) -> {
                    ComponentUpdatePayload<Integer> payload =
                            ComponentUpdatePayload.decode(packetId, buffer);
                    try {
                        client.execute(() -> applyComponentSync(payload, client, handler, getter));
                    } catch (RuntimeException exception) {
                        payload.buf().release();
                        throw exception;
                    }
                }
        );
    }

    private static void applyComponentSync(
            ComponentUpdatePayload<Integer> payload,
            Minecraft client,
            ClientPacketListener handler,
            BiFunction<ComponentUpdatePayload<Integer>, Minecraft, Optional<? extends dev.arakiel.gemini.component.Component>> getter
    ) {
        try {
            getter.apply(payload, client).ifPresent(component -> {
                if (component instanceof ComponentSync.AutoSyncedComponent synced) {
                    synced.applySyncPacket(payload.buf());
                }
            });
        } catch (UnknownComponentException exception) {
            handler.getConnection().disconnect(net.minecraft.network.chat.Component.literal(
                    exception.getMessage()
                            + "\n(you are probably missing a mod installed on the server)"
                            + ComponentsInternals.getClientOptionalModAdvice()
            ));
        } finally {
            payload.buf().release();
        }
    }
}
