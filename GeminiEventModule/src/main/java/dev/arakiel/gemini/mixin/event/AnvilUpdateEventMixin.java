package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.enchant.AnvilUpdateEvent;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilUpdateEventMixin {
    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private String itemName;

    @Inject(method = "createResult", at = @At("RETURN"))
    private void gemini$anvilUpdate(CallbackInfo callback) {
        AnvilUpdateEvent event = new AnvilUpdateEvent(
                ((AnvilMenu) (Object) this).getSlot(AnvilMenu.INPUT_SLOT).getItem(),
                ((AnvilMenu) (Object) this).getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem(),
                this.itemName,
                ((AnvilMenu) (Object) this).getSlot(AnvilMenu.RESULT_SLOT).getItem(),
                this.cost.get()
        );
        GeminiEvents.post(event);
        ((AnvilMenu) (Object) this).getSlot(AnvilMenu.RESULT_SLOT).set(event.isCanceled()
                ? net.minecraft.world.item.ItemStack.EMPTY
                : event.getOutput());
        this.cost.set(event.getCost());
    }
}
