package dev.arakiel.gemini.event.client;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class GeminiGuiLayers {
    public static final ResourceLocation CAMERA_OVERLAYS = layer("camera_overlays");
    public static final ResourceLocation CROSSHAIR = layer("crosshair");
    public static final ResourceLocation HOTBAR = layer("hotbar");
    public static final ResourceLocation EXPERIENCE_LEVEL = layer("experience_level");
    public static final ResourceLocation EFFECTS = layer("effects");
    public static final ResourceLocation BOSS_OVERLAY = layer("boss_overlay");
    public static final ResourceLocation SLEEP_OVERLAY = layer("sleep_overlay");
    public static final ResourceLocation DEMO_OVERLAY = layer("demo_overlay");
    public static final ResourceLocation DEBUG_OVERLAY = layer("debug_overlay");
    public static final ResourceLocation SCOREBOARD_SIDEBAR = layer("scoreboard_sidebar");
    public static final ResourceLocation OVERLAY_MESSAGE = layer("overlay_message");
    public static final ResourceLocation TITLE = layer("title");
    public static final ResourceLocation CHAT = layer("chat");
    public static final ResourceLocation TAB_LIST = layer("tab_list");
    public static final ResourceLocation SUBTITLE_OVERLAY = layer("subtitle_overlay");
    public static final ResourceLocation SAVING_INDICATOR = layer("saving_indicator");

    public static final List<ResourceLocation> ALL = List.of(
            CAMERA_OVERLAYS,
            CROSSHAIR,
            HOTBAR,
            EXPERIENCE_LEVEL,
            EFFECTS,
            BOSS_OVERLAY,
            SLEEP_OVERLAY,
            DEMO_OVERLAY,
            DEBUG_OVERLAY,
            SCOREBOARD_SIDEBAR,
            OVERLAY_MESSAGE,
            TITLE,
            CHAT,
            TAB_LIST,
            SUBTITLE_OVERLAY,
            SAVING_INDICATOR
    );

    private GeminiGuiLayers() {
    }

    private static ResourceLocation layer(String path) {
        return ResourceLocation.fromNamespaceAndPath("minecraft", path);
    }
}
