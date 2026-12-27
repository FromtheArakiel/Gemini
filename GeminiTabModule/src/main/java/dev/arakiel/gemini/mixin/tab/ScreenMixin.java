package dev.arakiel.gemini.mixin.tab;

import dev.arakiel.gemini.tab.client.GeminiTabsClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(
            method = "extractBackground",
            at = @At("RETURN")
    )
    private void gemini$renderTabBackgrounds(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo callback
    ) {
        Screen screen = (Screen) (Object) this;
        if (screen instanceof AbstractContainerScreen<?>) {
            GeminiTabsClient.renderBackgrounds(graphics, screen, mouseX, mouseY);
        }
    }
}
