package dev.arakiel.gemini.mixin.component.entity;

import dev.arakiel.gemini.component.ComponentContainer;
import dev.arakiel.gemini.component.ComponentKey;
import dev.arakiel.gemini.component.ComponentProvider;
import dev.arakiel.gemini.component.ComponentSync;
import dev.arakiel.gemini.component.internal.network.ComponentUpdatePayload;
import dev.arakiel.gemini.component.internal.entity.GeminiEntityComponents;
import dev.arakiel.gemini.component.internal.entity.GeminiEntityInternals;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import javax.annotation.Nonnull;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class MixinEntity implements ComponentProvider {
   @Unique
   private ComponentContainer gemini$components;
   @Shadow
   private Level level;

   @Shadow
   public abstract int getId();

   @Shadow
   public abstract RegistryAccess registryAccess();

   @Inject(
      method = {"<init>*"},
      at = {@At("RETURN")}
   )
   private void gemini$initDataTracker(CallbackInfo ci) {
      this.gemini$components = GeminiEntityInternals.createEntityComponentContainer((Entity)(Object)this);
   }

   @Inject(
      method = {"saveWithoutId"},
      at = {@At("RETURN")}
   )
   private void gemini$toTag(ValueOutput output, CallbackInfo ci) {
      CompoundTag root = new CompoundTag();
      this.gemini$components.toTag(root, this.registryAccess());
      root.getCompound("gemini_components").ifPresent(components ->
              output.store("gemini_components", CompoundTag.CODEC, components)
      );
   }

   @Inject(
      method = {"load"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V",
         shift = Shift.AFTER
      )}
   )
   private void gemini$fromTag(ValueInput input, CallbackInfo ci) {
      input.read("gemini_components", CompoundTag.CODEC).ifPresent(components -> {
         CompoundTag root = new CompoundTag();
         root.put("gemini_components", components);
         this.gemini$components.fromTag(root, this.registryAccess());
      });
   }

   @Nonnull
   @Override
   public ComponentContainer gemini$getComponentContainer() {
      return this.gemini$components;
   }

   @Override
   public Iterable<ServerPlayer> gemini$getRecipientsForComponentSync() {
      Entity holder = (Entity)(Object)this;
      if (!this.level.isClientSide()) {
         Deque<ServerPlayer> watchers = new ArrayDeque<>(PlayerLookup.tracking(holder));
         if (holder instanceof ServerPlayer player && player.connection != null) {
            watchers.addFirst(player);
         }

         return watchers;
      } else {
         return List.of();
      }
   }

   public <C extends ComponentSync.AutoSyncedComponent> ComponentUpdatePayload<?> gemini$toComponentPacket(
      ComponentKey<? super C> key, boolean required, RegistryFriendlyByteBuf data
   ) {
      return new ComponentUpdatePayload<>(GeminiEntityComponents.PACKET_ID, this.getId(), required, key.getId(), data);
   }
}
