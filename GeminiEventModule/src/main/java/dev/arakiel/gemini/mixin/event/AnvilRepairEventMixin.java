package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.enchant.AnvilRepairEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Constant;

@Mixin(AnvilMenu.class)
public abstract class AnvilRepairEventMixin {
    @Unique
    private static final ThreadLocal<AnvilRepairEvent> GEMINI_REPAIR_EVENT = new ThreadLocal<>();

    @Inject(method = "onTake", at = @At("HEAD"))
    private void gemini$anvilRepair(Player player, ItemStack output, CallbackInfo callback) {
        AnvilRepairEvent event = new AnvilRepairEvent(
                player,
                ((AnvilMenu) (Object) this).getSlot(AnvilMenu.INPUT_SLOT).getItem(),
                ((AnvilMenu) (Object) this).getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem(),
                output,
                0.12F
        );
        GEMINI_REPAIR_EVENT.set(event);
        GeminiEvents.post(event);
    }

    @Inject(method = "method_24922", at = @At("RETURN"))
    private static void gemini$clearRepairEvent(
            Player player,
            net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos,
            CallbackInfo callback
    ) {
        GEMINI_REPAIR_EVENT.remove();
    }

    @ModifyConstant(method = "method_24922", constant = @Constant(floatValue = 0.12F))
    private static float gemini$breakChance(float original) {
        AnvilRepairEvent event = GEMINI_REPAIR_EVENT.get();
        return event == null
                ? original
                : event.getBreakChance();
    }
}
