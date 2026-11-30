package dev.arakiel.gemini.event.internal;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.client.RegisterGuiLayersEvent;
import dev.arakiel.gemini.event.client.RenderGuiLayerEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GeminiGuiLayerRuntime {
    private static volatile List<RegisterGuiLayersEvent.Operation> operations = List.of();

    private GeminiGuiLayerRuntime() {
    }

    public static synchronized void install(RegisterGuiLayersEvent event) {
        operations = event.getOperations();
    }

    public static LayeredDraw build(Map<ResourceLocation, LayeredDraw.Layer> defaults) {
        LinkedHashMap<ResourceLocation, LayeredDraw.Layer> layers = new LinkedHashMap<>();
        layers.putAll(defaults);

        for (RegisterGuiLayersEvent.Operation operation : operations) {
            if (operation instanceof RegisterGuiLayersEvent.TransformLayer transform) {
                LayeredDraw.Layer current = layers.get(transform.id());
                if (current == null) {
                    throw new IllegalStateException("Unknown GUI layer during build: " + transform.id());
                }
                LayeredDraw.Layer transformed = transform.transformer().apply(current);
                if (transformed == null) {
                    throw new IllegalStateException("GUI layer transform returned null: " + transform.id());
                }
                layers.put(transform.id(), transformed);
            } else if (operation instanceof RegisterGuiLayersEvent.AddLayer add) {
                if (layers.containsKey(add.id())) {
                    throw new IllegalStateException("Duplicate GUI layer during build: " + add.id());
                }
                List<Map.Entry<ResourceLocation, LayeredDraw.Layer>> entries =
                        new ArrayList<>(layers.entrySet());
                int insertion = add.ordering() == RegisterGuiLayersEvent.Ordering.BEFORE
                        ? 0
                        : entries.size();
                if (add.anchor() != null) {
                    insertion = -1;
                    for (int index = 0; index < entries.size(); index++) {
                        if (entries.get(index).getKey().equals(add.anchor())) {
                            insertion = index + (add.ordering() == RegisterGuiLayersEvent.Ordering.AFTER ? 1 : 0);
                            break;
                        }
                    }
                    if (insertion < 0) {
                        throw new IllegalStateException("Unknown GUI layer anchor during build: " + add.anchor());
                    }
                }

                LinkedHashMap<ResourceLocation, LayeredDraw.Layer> rebuilt = new LinkedHashMap<>();
                for (int index = 0; index <= entries.size(); index++) {
                    if (index == insertion) {
                        rebuilt.put(add.id(), add.layer());
                    }
                    if (index < entries.size()) {
                        Map.Entry<ResourceLocation, LayeredDraw.Layer> entry = entries.get(index);
                        rebuilt.put(entry.getKey(), entry.getValue());
                    }
                }
                layers = rebuilt;
            }
        }

        LayeredDraw draw = new LayeredDraw();
        layers.forEach((name, layer) -> draw.add(new NamedLayer(name, layer)));
        return draw;
    }

    private record NamedLayer(ResourceLocation name, LayeredDraw.Layer delegate)
            implements LayeredDraw.Layer {
        @Override
        public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
            RenderGuiLayerEvent.Pre pre = new RenderGuiLayerEvent.Pre(
                    graphics,
                    deltaTracker,
                    this.name,
                    this.delegate
            );
            GeminiEvents.post(pre);
            if (pre.isCanceled()) {
                return;
            }
            this.delegate.render(graphics, deltaTracker);
            GeminiEvents.post(new RenderGuiLayerEvent.Post(
                    graphics,
                    deltaTracker,
                    this.name,
                    this.delegate
            ));
        }
    }
}
