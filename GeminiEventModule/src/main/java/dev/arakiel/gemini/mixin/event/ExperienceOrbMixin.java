package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.entity.player.PlayerXpPickupEvent;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    @Shadow
    private int value;

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void gemini$xpPickup(Player player, CallbackInfo callback) {
        if (player.level().isClientSide) {
            return;
        }
        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        PlayerXpPickupEvent event = new PlayerXpPickupEvent(player, orb, orb.getValue());
        GeminiEvents.post(event);
        if (event.isCanceled()) {
            callback.cancel();
            return;
        }
        this.value = event.getAmount();
    }
}
