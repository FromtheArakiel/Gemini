package dev.arakiel.gemini.event.client;

import dev.arakiel.gemini.event.Cancelable;
import dev.arakiel.gemini.event.GeminiEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public abstract class RenderGuiLayerEvent extends GeminiEvent {
    public enum Phase {
        PRE,
        POST
    }

    private final GuiGraphics graphics;
    private final ResourceLocation name;
    private final LayeredDraw.Layer layer;
    private final DeltaTracker deltaTracker;
    private final Phase phase;

    protected RenderGuiLayerEvent(
            GuiGraphics graphics,
            DeltaTracker deltaTracker,
            ResourceLocation name,
            LayeredDraw.Layer layer,
            Phase phase
    ) {
        this.graphics = Objects.requireNonNull(graphics, "graphics");
        this.name = Objects.requireNonNull(name, "name");
        this.layer = Objects.requireNonNull(layer, "layer");
        this.deltaTracker = Objects.requireNonNull(deltaTracker, "deltaTracker");
        this.phase = Objects.requireNonNull(phase, "phase");
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public ResourceLocation getName() {
        return this.name;
    }

    public LayeredDraw.Layer getLayer() {
        return this.layer;
    }

    public DeltaTracker getDeltaTracker() {
        return this.deltaTracker;
    }

    public Phase getPhase() {
        return this.phase;
    }

    @Cancelable
    public static final class Pre extends RenderGuiLayerEvent {
        public Pre(
                GuiGraphics graphics,
                DeltaTracker deltaTracker,
                ResourceLocation name,
                LayeredDraw.Layer layer
        ) {
            super(graphics, deltaTracker, name, layer, Phase.PRE);
        }
    }

    public static final class Post extends RenderGuiLayerEvent {
        public Post(
                GuiGraphics graphics,
                DeltaTracker deltaTracker,
                ResourceLocation name,
                LayeredDraw.Layer layer
        ) {
            super(graphics, deltaTracker, name, layer, Phase.POST);
        }
    }
}
