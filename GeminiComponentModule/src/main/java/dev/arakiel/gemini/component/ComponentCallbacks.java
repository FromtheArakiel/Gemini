package dev.arakiel.gemini.component;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class ComponentCallbacks {
    private ComponentCallbacks() {
    }

    @FunctionalInterface
    public interface PlayerSync {
        Event<PlayerSync> EVENT = EventFactory.createArrayBacked(
                PlayerSync.class,
                player -> {
                },
                listeners -> player -> {
                    for (PlayerSync callback : listeners) {
                        callback.onPlayerSync(player);
                    }
                }
        );

        void onPlayerSync(ServerPlayer player);
    }

    @FunctionalInterface
    public interface TrackingStart {
        Event<TrackingStart> EVENT = EventFactory.createArrayBacked(
                TrackingStart.class,
                (player, entity) -> {
                },
                listeners -> (player, entity) -> {
                    for (TrackingStart callback : listeners) {
                        callback.onPlayerStartTracking(player, entity);
                    }
                }
        );

        void onPlayerStartTracking(ServerPlayer player, Entity entity);
    }
}
