package dev.arakiel.gemini.mixin.client.event;

import dev.arakiel.gemini.event.internal.GeminiItemDecorationRuntime;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class RegisterItemDecorationsEventMixin {
    @Inject(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("RETURN")
    )
    private void gemini$renderItemDecorations(
            Font font,
            ItemStack stack,
            int x,
            int y,
            @Nullable String text,
            CallbackInfo callback
    ) {
        GeminiItemDecorationRuntime.render(
                (GuiGraphics) (Object) this,
                font,
                stack,
                x,
                y
        );
    }
}
