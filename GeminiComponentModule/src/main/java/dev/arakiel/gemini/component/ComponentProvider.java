package dev.arakiel.gemini.component;

import dev.arakiel.gemini.component.internal.network.ComponentUpdatePayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface ComponentProvider extends ComponentAccess {
    ComponentContainer gemini$getComponentContainer();

    default Iterable<ServerPlayer> gemini$getRecipientsForComponentSync() {
        return List.of();
    }

    @Nullable
    default <C extends ComponentSync.AutoSyncedComponent> ComponentUpdatePayload<?> gemini$toComponentPacket(
            ComponentKey<? super C> key,
            boolean required,
            FriendlyByteBuf data
    ) {
        return null;
    }
}
