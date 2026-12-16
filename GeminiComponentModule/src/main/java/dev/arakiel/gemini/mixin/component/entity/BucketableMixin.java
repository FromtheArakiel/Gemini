package dev.arakiel.gemini.mixin.component.entity;

import dev.arakiel.gemini.component.ComponentProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bucketable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Bucketable.class})
public interface BucketableMixin {
   @Inject(
      method = {"lambda$saveDefaultDataToBucketTag$0"},
      at = {@At("RETURN")}
   )
   private static void gemini$writeComponentsToStack(Mob mobEntity, CompoundTag nbtCompound, CallbackInfo ci) {
      ((ComponentProvider) (Object) mobEntity).gemini$getComponentContainer().toTag(nbtCompound, mobEntity.registryAccess());
   }

   @Inject(
      method = {"loadDefaultDataFromBucketTag(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("RETURN")}
   )
   private static void gemini$readComponentsFromStack(Mob entity, CompoundTag nbt, CallbackInfo ci) {
      ((ComponentProvider) (Object) entity).gemini$getComponentContainer().fromTag(nbt, entity.registryAccess());
   }
}
