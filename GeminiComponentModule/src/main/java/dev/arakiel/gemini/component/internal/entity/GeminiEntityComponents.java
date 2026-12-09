package dev.arakiel.gemini.component.internal.entity;

import com.mojang.datafixers.util.Unit;
import dev.arakiel.gemini.component.Component;
import dev.arakiel.gemini.component.ComponentCallbacks;
import dev.arakiel.gemini.component.ComponentKey;
import dev.arakiel.gemini.component.ComponentProvider;
import dev.arakiel.gemini.component.ComponentSync;
import dev.arakiel.gemini.component.RespawnCopyStrategy;
import dev.arakiel.gemini.component.internal.base.ComponentsInternals;
import dev.arakiel.gemini.component.internal.network.ComponentUpdatePayload;
import dev.arakiel.gemini.component.internal.network.MorePacketCodecs;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public final class GeminiEntityComponents {
    public static final ResourceLocation PACKET_ID = ComponentUpdatePayload.id("entity_sync");
    public static final ResourceLocation C2S_SELF_PACKET_ID =
            ComponentUpdatePayload.id("player_message_c2s");
    private static final Set<ResourceLocation> unknownC2SPlayerComponents = new HashSet<>();

    private GeminiEntityComponents() {
    }

    public static void init() {
        ComponentUpdatePayload.register(PACKET_ID, MorePacketCodecs.VAR_INT);
        ComponentUpdatePayload.register(C2S_SELF_PACKET_ID, MorePacketCodecs.EMPTY);

        if (FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1")) {
            ComponentCallbacks.PlayerSync.EVENT.register(player -> syncEntityComponents(player, player));
            ComponentCallbacks.TrackingStart.EVENT.register(GeminiEntityComponents::syncEntityComponents);
            ServerPlayNetworking.registerGlobalReceiver(
                    C2S_SELF_PACKET_ID,
                    (server, player, handler, buffer, sender) -> {
                        ComponentUpdatePayload<Unit> payload =
                                ComponentUpdatePayload.decode(C2S_SELF_PACKET_ID, buffer);
                        requireFullyRead(buffer, C2S_SELF_PACKET_ID);
                        server.execute(() -> handleC2SMessage(player, payload));
                    }
            );
        }

        if (FabricLoader.getInstance().isModLoaded("fabric-lifecycle-events-v1")) {
            ServerEntityEvents.ENTITY_LOAD.register((entity, level) ->
                    ((ComponentProvider) entity).gemini$getComponentContainer().onServerLoad());
            ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) ->
                    ((ComponentProvider) entity).gemini$getComponentContainer().onServerUnload());
        }

        ServerLivingEntityEvents.MOB_CONVERSION.register(
                RespawnCopyStrategy.EVENT_PHASE,
                GeminiEntityComponents::copyData
        );
        ServerPlayerEvents.COPY_FROM.register(
                RespawnCopyStrategy.EVENT_PHASE,
                GeminiEntityComponents::copyData
        );
        StaticEntityComponentPlugin.INSTANCE.ensureInitialized();
    }

    private static void handleC2SMessage(
            ServerPlayer player,
            ComponentUpdatePayload<Unit> payload
    ) {
        try {
            Optional<ComponentKey<?>> componentKey = payload.componentKey();
            if (componentKey.isPresent()) {
                if (componentKey.get().getNullable(player) instanceof ComponentSync.SelfMessaging synced) {
                    synced.handleC2SMessage(payload.buf());
                } else if (payload.required()
                        && (unknownC2SPlayerComponents.add(payload.componentKeyId())
                        || FabricLoader.getInstance().isDevelopmentEnvironment())) {
                    ComponentsInternals.LOGGER.warn(
                            "Received an update for component {} from player {}, but this component is not registered for player entities",
                            payload.componentKeyId(),
                            player
                    );
                }
            } else if (payload.required()
                    && (unknownC2SPlayerComponents.add(payload.componentKeyId())
                    || FabricLoader.getInstance().isDevelopmentEnvironment())) {
                ComponentsInternals.LOGGER.warn(
                        "Received an update for unknown component {} from player {}",
                        payload.componentKeyId(),
                        player
                );
            }
        } finally {
            payload.buf().release();
        }
    }

    private static void copyData(
            LivingEntity original,
            LivingEntity clone,
            boolean keepInventory
    ) {
        for (ComponentKey<?> key : ((ComponentProvider) original).gemini$getComponentContainer().keys()) {
            if (key.isProvidedBy(clone)) {
                copyData(original, clone, original.level().registryAccess(), false, keepInventory, true, key);
            }
        }
    }

    private static void copyData(ServerPlayer original, ServerPlayer clone, boolean lossless) {
        boolean keepInventory = original.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)
                || clone.isSpectator();

        for (ComponentKey<?> key : ((ComponentProvider) original).gemini$getComponentContainer().keys()) {
            copyData(
                    original,
                    clone,
                    original.level().registryAccess(),
                    lossless,
                    keepInventory,
                    !((SwitchablePlayerEntity) original).gemini$isSwitchingCharacter(),
                    key
            );
        }
    }

    @SuppressWarnings("unchecked")
    private static <C extends Component> void copyData(
            LivingEntity original,
            LivingEntity clone,
            RegistryAccess registryAccess,
            boolean lossless,
            boolean keepInventory,
            boolean sameCharacter,
            ComponentKey<C> key
    ) {
        C from = key.get(original);
        C to = key.get(clone);
        RespawnCopyStrategy.get(key, (Class<? extends LivingEntity>) original.getClass())
                .copyForRespawn(from, to, registryAccess, lossless, keepInventory, sameCharacter);
    }

    private static void syncEntityComponents(ServerPlayer player, Entity tracked) {
        ComponentProvider provider = (ComponentProvider) tracked;
        for (ComponentKey<?> key : provider.gemini$getComponentContainer().keys()) {
            key.syncWith(player, provider);
        }
    }

    private static void requireFullyRead(FriendlyByteBuf buffer, ResourceLocation channel) {
        if (buffer.isReadable()) {
            throw new IllegalArgumentException(
                    "Trailing bytes for " + channel + ": " + buffer.readableBytes()
            );
        }
    }
}
