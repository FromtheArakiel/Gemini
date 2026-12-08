package dev.arakiel.gemini.mixin.tab;

import dev.arakiel.gemini.tab.client.GeminiTabsClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Inject(
            method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At("RETURN")
    )
    private void gemini$renderTabBackgrounds(
            GuiGraphics graphics,
            float partialTick,
            int mouseX,
            int mouseY,
            CallbackInfo callback
    ) {
        GeminiTabsClient.renderBackgrounds(
                graphics,
                (AbstractContainerScreen<?>) (Object) this,
                mouseX,
                mouseY
        );
    }
}
