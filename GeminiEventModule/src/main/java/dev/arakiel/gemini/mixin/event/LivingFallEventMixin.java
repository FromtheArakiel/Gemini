package dev.arakiel.gemini.mixin.event;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.entity.living.LivingFallEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntity.class)
public abstract class LivingFallEventMixin {
    @WrapMethod(method = "causeFallDamage")
    private boolean gemini$fall(
            float distance,
            float damageMultiplier,
            DamageSource source,
            Operation<Boolean> original
    ) {
        LivingFallEvent event = new LivingFallEvent(
                (LivingEntity) (Object) this,
                distance,
                damageMultiplier
        );
        GeminiEvents.post(event);
        if (event.isCanceled()) {
            return false;
        }
        return original.call(
                event.getDistance(),
                event.getDamageMultiplier(),
                source
        );
    }
}
