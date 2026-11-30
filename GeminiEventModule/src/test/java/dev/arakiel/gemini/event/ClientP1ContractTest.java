package dev.arakiel.gemini.event;

import dev.arakiel.gemini.event.client.GeminiGuiLayers;
import dev.arakiel.gemini.event.client.GeminiItemDecorator;
import dev.arakiel.gemini.event.client.RegisterGuiLayersEvent;
import dev.arakiel.gemini.event.client.RegisterItemDecorationsEvent;
import dev.arakiel.gemini.event.client.RenderGuiLayerEvent;
import dev.arakiel.gemini.event.client.RenderHighlightEvent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientP1ContractTest {
    private static final LayeredDraw.Layer NOOP = (graphics, deltaTracker) -> {
    };

    @Test
    void guiLayerEventSupportsOrderingWrappingAndReplacement() {
        RegisterGuiLayersEvent event = new RegisterGuiLayersEvent();
        ResourceLocation testLayer = ResourceLocation.fromNamespaceAndPath("gemini", "gametest_layer");
        event.registerBelowAll(
                ResourceLocation.fromNamespaceAndPath("gemini", "below_all"),
                NOOP
        );
        event.registerAbove(GeminiGuiLayers.HOTBAR, testLayer, NOOP);
        event.wrapLayer(GeminiGuiLayers.CROSSHAIR, original -> NOOP);
        event.replaceLayer(GeminiGuiLayers.TITLE, NOOP);

        assertEquals(4, event.getOperations().size());
        assertTrue(event.getKnownLayers().contains(testLayer));
        assertThrows(
                IllegalArgumentException.class,
                () -> event.registerAbove(
                        ResourceLocation.fromNamespaceAndPath("gemini", "missing"),
                        ResourceLocation.fromNamespaceAndPath("gemini", "invalid"),
                        NOOP
                )
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> event.registerBelowAll(testLayer, NOOP)
        );
    }

    @Test
    void itemDecorationApiMatchesNeoForgeRenderContract() throws NoSuchMethodException {
        RegisterItemDecorationsEvent.class.getMethod(
                "register",
                ItemLike.class,
                GeminiItemDecorator.class
        );
        RegisterItemDecorationsEvent.class.getMethod("getDecorators");
        GeminiItemDecorator.class.getMethod(
                "render",
                GuiGraphics.class,
                Font.class,
                ItemStack.class,
                int.class,
                int.class
        );
    }

    @Test
    void guiAndHighlightExposeNeoForgeStyleTargets() throws NoSuchMethodException {
        RenderGuiLayerEvent.class.getMethod("getName");
        RenderGuiLayerEvent.class.getMethod("getLayer");
        assertEquals(
                net.minecraft.world.phys.BlockHitResult.class,
                RenderHighlightEvent.Block.class.getMethod("getTarget").getReturnType()
        );
        assertEquals(
                net.minecraft.world.phys.EntityHitResult.class,
                RenderHighlightEvent.Entity.class.getMethod("getTarget").getReturnType()
        );
    }
}
