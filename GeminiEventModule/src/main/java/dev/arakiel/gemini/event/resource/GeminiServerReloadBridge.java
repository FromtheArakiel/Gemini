package dev.arakiel.gemini.event.resource;

import dev.arakiel.gemini.event.GeminiEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleReloadInstance;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class GeminiServerReloadBridge implements IdentifiableResourceReloadListener {
    @Override
    public ResourceLocation getFabricId() {
        return ResourceLocation.fromNamespaceAndPath("gemini", "server_reload_bridge");
    }

    @Override
    public CompletableFuture<Void> reload(
            PreparationBarrier barrier,
            ResourceManager resourceManager,
            ProfilerFiller prepareProfiler,
            ProfilerFiller applyProfiler,
            Executor prepareExecutor,
            Executor applyExecutor
    ) {
        AddReloadListenerEvent event = new AddReloadListenerEvent();
        GeminiEvents.post(event);
        CompletableFuture<Unit> preparationBarrier =
                barrier.wait(Unit.INSTANCE);
        List<PreparableReloadListener> listeners = event.getListeners().stream()
                .map(listener -> (PreparableReloadListener) listener)
                .toList();
        return SimpleReloadInstance.of(
                resourceManager,
                listeners,
                prepareExecutor,
                applyExecutor,
                preparationBarrier
        ).done().<Void>thenApply(ignored -> null);
    }
}
