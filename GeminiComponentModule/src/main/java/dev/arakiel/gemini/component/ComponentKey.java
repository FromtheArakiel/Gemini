package dev.arakiel.gemini.component;

import dev.arakiel.gemini.component.internal.base.ComponentsInternals;
import dev.arakiel.gemini.component.internal.base.asm.ComponentBootstrap;
import dev.arakiel.gemini.component.internal.network.ComponentUpdatePayload;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@ApiStatus.NonExtendable
public abstract class ComponentKey<C extends Component> {
    private final ResourceLocation id;
    private final Class<C> componentClass;

    public final ResourceLocation getId() {
        return this.id;
    }

    public final Class<C> getComponentClass() {
        return this.componentClass;
    }

    @Contract(pure = true)
    @Nullable
    public C getNullable(Object provider) {
        return this.getInternal(((ComponentProvider) provider).gemini$getComponentContainer());
    }

    public final C get(Object provider) {
        C component = this.getInternal(((ComponentProvider) provider).gemini$getComponentContainer());
        assert component == null || this.getComponentClass().isInstance(component);
        if (component == null) {
            try {
                throw new NoSuchElementException(provider + " provides no component of type " + this.getId());
            } catch (NullPointerException exception) {
                NoSuchElementException replacement = new NoSuchElementException(this.getId() + " not available");
                replacement.addSuppressed(exception);
                throw replacement;
            }
        }
        return component;
    }

    public final Optional<C> maybeGet(@Nullable Object provider) {
        return provider instanceof ComponentProvider componentProvider
                ? Optional.ofNullable(this.getInternal(componentProvider.gemini$getComponentContainer()))
                : Optional.empty();
    }

    @Contract(pure = true)
    public boolean isProvidedBy(Object provider) {
        return this.getNullable(provider) != null;
    }

    public void sync(Object provider) {
        if (this.get(provider) instanceof ComponentSync.AutoSyncedComponent synced) {
            this.sync(provider, synced, synced);
        }
    }

    public void sync(Object provider, ComponentSync.PacketWriter packetWriter) {
        if (this.get(provider) instanceof ComponentSync.AutoSyncedComponent synced) {
            this.sync(provider, packetWriter, synced);
        }
    }

    public void sync(
            Object provider,
            ComponentSync.PacketWriter packetWriter,
            ComponentSync.PlayerPredicate predicate
    ) {
        for (ServerPlayer player : ((ComponentProvider) provider).gemini$getRecipientsForComponentSync()) {
            this.syncWith(player, (ComponentProvider) provider, packetWriter, predicate);
        }
    }

    @ApiStatus.Experimental
    public void syncWith(ServerPlayer player, ComponentProvider provider) {
        if (this.get(provider) instanceof ComponentSync.AutoSyncedComponent synced) {
            this.syncWith(player, provider, synced, synced);
        }
    }

    @ApiStatus.Experimental
    public void syncWith(
            ServerPlayer player,
            ComponentProvider provider,
            ComponentSync.PacketWriter writer,
            ComponentSync.PlayerPredicate predicate
    ) {
        if (!predicate.shouldSyncWith(player)) {
            return;
        }

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        boolean handedOff = false;
        try {
            writer.writeSyncPacket(buffer, player);
            ComponentUpdatePayload<?> payload = provider.gemini$toComponentPacket(
                    this,
                    predicate.isRequiredOnClient(),
                    buffer
            );
            if (payload == null) {
                return;
            }
            if (ServerPlayNetworking.canSend(player, payload.type())) {
                handedOff = true;
                ComponentUpdatePayload.send(player, payload);
            } else {
                payload.buf().release();
                handedOff = true;
                if (predicate.isRequiredOnClient()) {
                    player.connection.disconnect(net.minecraft.network.chat.Component.literal(
                            "This server requires Gemini Components (unhandled packet: "
                                    + payload.type()
                                    + ")"
                                    + ComponentsInternals.getClientOptionalModAdvice()
                    ));
                }
            }
        } finally {
            if (!handedOff) {
                buffer.release();
            }
        }
    }

    @Override
    public final String toString() {
        return this.getClass().getSimpleName() + "[\"" + this.id + "\"]";
    }

    @ApiStatus.Internal
    protected ComponentKey(ResourceLocation id, Class<C> componentClass) {
        if (!ComponentBootstrap.INSTANCE.isGenerated(this.getClass())) {
            throw new IllegalStateException();
        }
        this.componentClass = componentClass;
        this.id = Objects.requireNonNull(id, "id");
    }

    @Contract(pure = true)
    @ApiStatus.Internal
    @Nullable
    public abstract C getInternal(ComponentContainer container);

    @ApiStatus.Internal
    public C getFromContainer(ComponentContainer container) {
        return Objects.requireNonNull(this.getInternal(container));
    }
}
