package dev.arakiel.gemini.component;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public interface RespawnableComponent<C extends Component> extends Component, CopyableComponent<C> {
   @Contract(
      pure = true
   )
   default boolean shouldCopyForRespawn(boolean lossless, boolean keepInventory, boolean sameCharacter) {
      return lossless;
   }

   default void copyForRespawn(C original, RegistryAccess registryLookup, boolean lossless, boolean keepInventory, boolean sameCharacter) {
      this.copyFrom(original, registryLookup);
   }

   @Override
   default void copyFrom(C other, RegistryAccess registryLookup) {
      CompoundTag tag = new CompoundTag();
      other.writeToNbt(tag, registryLookup);
      this.readFromNbt(tag, registryLookup);
   }
}
