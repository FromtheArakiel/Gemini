package dev.arakiel.gemini.mixin.event;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.block.FarmlandTrampleEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FarmBlock.class)
public abstract class FarmBlockMixin {
    @WrapOperation(
            method = "fallOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/FarmBlock;turnToDirt(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"
            )
    )
    private static void gemini$trample(
            Entity entity,
            BlockState state,
            Level level,
            BlockPos pos,
            Operation<Void> original
    ) {
        FarmlandTrampleEvent event = new FarmlandTrampleEvent(
                level,
                pos,
                state,
                entity,
                entity.fallDistance
        );
        GeminiEvents.post(event);
        if (!event.isCanceled()) {
            original.call(entity, state, level, pos);
        }
    }
}
