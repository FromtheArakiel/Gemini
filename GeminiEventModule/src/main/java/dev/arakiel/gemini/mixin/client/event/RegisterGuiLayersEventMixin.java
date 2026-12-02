package dev.arakiel.gemini.mixin.client.event;

import dev.arakiel.gemini.event.client.GeminiGuiLayers;
import dev.arakiel.gemini.event.internal.GeminiGuiLayerRuntime;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashMap;
import java.util.Map;

@Mixin(Gui.class)
public abstract class RegisterGuiLayersEventMixin {
    @Shadow
    @Final
    @Mutable
    private LayeredDraw layers;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private BossHealthOverlay bossOverlay;

    @Shadow
    @Final
    private DebugScreenOverlay debugOverlay;

    @Shadow
    @Final
    private SubtitleOverlay subtitleOverlay;

    @Shadow
    private void renderCameraOverlays(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderCrosshair(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderHotbarAndDecorations(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderExperienceLevel(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderEffects(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderSleepOverlay(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderDemoOverlay(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderScoreboardSidebar(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderOverlayMessage(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderTitle(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderChat(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    private void renderTabList(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Shadow
    public void renderSavingIndicator(GuiGraphics graphics, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void gemini$buildGuiLayers(Minecraft minecraft, CallbackInfo callback) {
        Map<ResourceLocation, LayeredDraw.Layer> defaults = new LinkedHashMap<>();
        defaults.put(GeminiGuiLayers.CAMERA_OVERLAYS, gemini$hidden(this::renderCameraOverlays));
        defaults.put(GeminiGuiLayers.CROSSHAIR, gemini$hidden(this::renderCrosshair));
        defaults.put(GeminiGuiLayers.HOTBAR, gemini$hidden(this::renderHotbarAndDecorations));
        defaults.put(GeminiGuiLayers.EXPERIENCE_LEVEL, gemini$hidden(this::renderExperienceLevel));
        defaults.put(GeminiGuiLayers.EFFECTS, gemini$hidden(this::renderEffects));
        defaults.put(GeminiGuiLayers.BOSS_OVERLAY, gemini$hidden((graphics, deltaTracker) -> {
            this.bossOverlay.render(graphics);
        }));
        defaults.put(GeminiGuiLayers.SLEEP_OVERLAY, this::renderSleepOverlay);
        defaults.put(GeminiGuiLayers.DEMO_OVERLAY, gemini$hidden(this::renderDemoOverlay));
        defaults.put(GeminiGuiLayers.DEBUG_OVERLAY, gemini$hidden((graphics, deltaTracker) -> {
            if (this.debugOverlay.showDebugScreen()) {
                this.debugOverlay.render(graphics);
            }
        }));
        defaults.put(GeminiGuiLayers.SCOREBOARD_SIDEBAR, gemini$hidden(this::renderScoreboardSidebar));
        defaults.put(GeminiGuiLayers.OVERLAY_MESSAGE, gemini$hidden(this::renderOverlayMessage));
        defaults.put(GeminiGuiLayers.TITLE, gemini$hidden(this::renderTitle));
        defaults.put(GeminiGuiLayers.CHAT, gemini$hidden(this::renderChat));
        defaults.put(GeminiGuiLayers.TAB_LIST, gemini$hidden(this::renderTabList));
        defaults.put(GeminiGuiLayers.SUBTITLE_OVERLAY, gemini$hidden((graphics, deltaTracker) -> {
            this.subtitleOverlay.render(graphics);
        }));
        defaults.put(GeminiGuiLayers.SAVING_INDICATOR, gemini$hidden(this::renderSavingIndicator));
        this.layers = GeminiGuiLayerRuntime.build(defaults);
    }

    @Unique
    private LayeredDraw.Layer gemini$hidden(LayeredDraw.Layer layer) {
        return (graphics, deltaTracker) -> {
            if (!this.minecraft.options.hideGui) {
                layer.render(graphics, deltaTracker);
            }
        };
    }
}
