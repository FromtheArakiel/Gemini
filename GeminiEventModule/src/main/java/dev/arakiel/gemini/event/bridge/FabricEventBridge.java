package dev.arakiel.gemini.event.bridge;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.server.PlayerLoggedInEvent;
import dev.arakiel.gemini.event.server.PlayerLoggedOutEvent;
import dev.arakiel.gemini.event.server.ServerLifecycleEvent;
import dev.arakiel.gemini.event.server.ServerTickEvent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class FabricEventBridge {
    private FabricEventBridge() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                GeminiEvents.post(new ServerLifecycleEvent(
                        server,
                        ServerLifecycleEvent.Stage.STARTING
                )));
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                GeminiEvents.post(new ServerLifecycleEvent(
                        server,
                        ServerLifecycleEvent.Stage.STARTED
                )));
        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                GeminiEvents.post(new ServerLifecycleEvent(
                        server,
                        ServerLifecycleEvent.Stage.STOPPING
                )));
        ServerLifecycleEvents.SERVER_STOPPED.register(server ->
                GeminiEvents.post(new ServerLifecycleEvent(
                        server,
                        ServerLifecycleEvent.Stage.STOPPED
                )));

        ServerTickEvents.START_SERVER_TICK.register(server ->
                GeminiEvents.post(new ServerTickEvent(server, ServerTickEvent.Phase.PRE)));
        ServerTickEvents.END_SERVER_TICK.register(server ->
                GeminiEvents.post(new ServerTickEvent(server, ServerTickEvent.Phase.POST)));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                GeminiEvents.post(new PlayerLoggedInEvent(handler.player)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                GeminiEvents.post(new PlayerLoggedOutEvent(handler.player)));
    }
}
