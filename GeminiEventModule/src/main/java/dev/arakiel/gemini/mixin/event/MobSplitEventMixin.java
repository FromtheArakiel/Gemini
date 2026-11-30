package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.entity.living.MobSplitEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(Slime.class)
public abstract class MobSplitEventMixin {
    @Unique
    private final List<Mob> gemini$splitChildren = new ArrayList<>();

    @Unique
    private boolean gemini$shouldSplit;

    @Inject(method = "remove", at = @At("HEAD"))
    private void gemini$prepareSplit(Entity.RemovalReason reason, CallbackInfo callback) {
        Slime slime = (Slime) (Object) this;
        this.gemini$splitChildren.clear();
        this.gemini$shouldSplit = !slime.level().isClientSide
                && slime.getSize() > 1
                && slime.isDeadOrDying();
    }

    @Redirect(
            method = "remove",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"
            )
    )
    private boolean gemini$captureSplitChild(Level level, Entity child) {
        if (child instanceof Mob mob) {
            this.gemini$splitChildren.add(mob);
        }
        return true;
    }

    @Inject(
            method = "remove",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Mob;remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
                    shift = At.Shift.BEFORE
            )
    )
    private void gemini$dispatchSplit(Entity.RemovalReason reason, CallbackInfo callback) {
        Slime parent = (Slime) (Object) this;
        if (this.gemini$shouldSplit) {
            MobSplitEvent event = new MobSplitEvent(parent, this.gemini$splitChildren);
            GeminiEvents.post(event);
            if (!event.isCanceled()) {
                event.getChildren().forEach(parent.level()::addFreshEntity);
            }
        }
        this.gemini$splitChildren.clear();
        this.gemini$shouldSplit = false;
    }
}
