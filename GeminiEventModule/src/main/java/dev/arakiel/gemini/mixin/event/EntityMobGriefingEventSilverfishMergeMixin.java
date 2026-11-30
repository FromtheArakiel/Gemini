package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.entity.EntityMobGriefingEvent;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Silverfish;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.monster.Silverfish$SilverfishMergeWithStoneGoal")
public abstract class EntityMobGriefingEventSilverfishMergeMixin {
    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void gemini$mobGriefing(CallbackInfoReturnable<Boolean> callback) {
        PathfinderMob mob = ((RandomStrollGoalAccessor) this).gemini$getMob();
        if (mob instanceof Silverfish silverfish) {
            EntityMobGriefingEvent event = new EntityMobGriefingEvent(silverfish);
            GeminiEvents.post(event);
            if (!event.canGrief()) {
                callback.setReturnValue(false);
            }
        }
    }
}

@Mixin(RandomStrollGoal.class)
interface RandomStrollGoalAccessor {
    @Accessor("mob")
    PathfinderMob gemini$getMob();
}
