package dev.arakiel.gemini.event.internal;

import dev.arakiel.gemini.event.client.GeminiItemDecorator;
import dev.arakiel.gemini.event.client.RegisterItemDecorationsEvent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

public final class GeminiItemDecorationRuntime {
    private static volatile Map<Item, List<GeminiItemDecorator>> decorators = Map.of();

    private GeminiItemDecorationRuntime() {
    }

    public static synchronized void install(RegisterItemDecorationsEvent event) {
        decorators = event.getDecorators();
    }

    public static void render(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        List<GeminiItemDecorator> itemDecorators = decorators.get(stack.getItem());
        if (itemDecorators == null) {
            return;
        }
        for (GeminiItemDecorator decorator : itemDecorators) {
            if (!decorator.render(graphics, font, stack, x, y)) {
                break;
            }
        }
    }
}
