package dev.arakiel.gemini.event.client;

import dev.arakiel.gemini.event.GeminiEvent;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;

public class RegisterGuiLayersEvent extends GeminiEvent {
    public enum Ordering {
        BEFORE,
        AFTER
    }

    public sealed interface Operation permits AddLayer, TransformLayer {
    }

    public record AddLayer(
            @Nullable ResourceLocation anchor,
            Ordering ordering,
            ResourceLocation id,
            LayeredDraw.Layer layer
    ) implements Operation {
        public AddLayer {
            ordering = Objects.requireNonNull(ordering, "ordering");
            id = Objects.requireNonNull(id, "id");
            layer = Objects.requireNonNull(layer, "layer");
        }
    }

    public record TransformLayer(
            ResourceLocation id,
            UnaryOperator<LayeredDraw.Layer> transformer
    ) implements Operation {
        public TransformLayer {
            id = Objects.requireNonNull(id, "id");
            transformer = Objects.requireNonNull(transformer, "transformer");
        }
    }

    private final List<Operation> operations = new ArrayList<>();
    private final Set<ResourceLocation> knownLayers = new HashSet<>(GeminiGuiLayers.ALL);

    public void registerBelowAll(ResourceLocation id, LayeredDraw.Layer layer) {
        this.add(null, Ordering.BEFORE, id, layer);
    }

    public void registerBelow(ResourceLocation other, ResourceLocation id, LayeredDraw.Layer layer) {
        this.add(Objects.requireNonNull(other, "other"), Ordering.BEFORE, id, layer);
    }

    public void registerAbove(ResourceLocation other, ResourceLocation id, LayeredDraw.Layer layer) {
        this.add(Objects.requireNonNull(other, "other"), Ordering.AFTER, id, layer);
    }

    public void registerAboveAll(ResourceLocation id, LayeredDraw.Layer layer) {
        this.add(null, Ordering.AFTER, id, layer);
    }

    public void replaceLayer(ResourceLocation id, LayeredDraw.Layer replacement) {
        Objects.requireNonNull(replacement, "replacement");
        this.transformLayer(id, ignored -> replacement);
    }

    public void wrapLayer(ResourceLocation id, UnaryOperator<LayeredDraw.Layer> wrapper) {
        this.transformLayer(id, wrapper);
    }

    public List<Operation> getOperations() {
        return List.copyOf(this.operations);
    }

    public Set<ResourceLocation> getKnownLayers() {
        return Set.copyOf(this.knownLayers);
    }

    private void add(
            @Nullable ResourceLocation anchor,
            Ordering ordering,
            ResourceLocation id,
            LayeredDraw.Layer layer
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(layer, "layer");
        if (anchor != null && !this.knownLayers.contains(anchor)) {
            throw new IllegalArgumentException("Unknown GUI layer anchor: " + anchor);
        }
        if (!this.knownLayers.add(id)) {
            throw new IllegalArgumentException("GUI layer is already registered: " + id);
        }
        this.operations.add(new AddLayer(anchor, ordering, id, layer));
    }

    private void transformLayer(ResourceLocation id, UnaryOperator<LayeredDraw.Layer> transformer) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(transformer, "transformer");
        if (!this.knownLayers.contains(id)) {
            throw new IllegalArgumentException("Unknown GUI layer: " + id);
        }
        this.operations.add(new TransformLayer(id, transformer));
    }
}
