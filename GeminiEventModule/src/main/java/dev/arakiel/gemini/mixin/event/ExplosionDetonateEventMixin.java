package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.explosion.ExplosionDetonateEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(Explosion.class)
public abstract class ExplosionDetonateEventMixin {
    @Redirect(
            method = "explode",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
            )
    )
    private List<Entity> gemini$explosionDetonate(
            Level level,
            Entity source,
            net.minecraft.world.phys.AABB area
    ) {
        List<Entity> entities = level.getEntities(source, area);
        ExplosionDetonateEvent event = new ExplosionDetonateEvent(
                (Explosion) (Object) this,
                entities
        );
        GeminiEvents.post(event);
        return event.getAffectedEntities();
    }
}
