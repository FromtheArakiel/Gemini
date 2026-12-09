package dev.arakiel.gemini.mixin.component.base;

import dev.arakiel.gemini.component.Component;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Component.class})
public interface ComponentMixin {
   @Unique
   void gemini$readFromNbt(CompoundTag var1);

   @Unique
   void gemini$writeToNbt(CompoundTag var1);

   /**
    * @author Gemini
    * @reason Routes legacy component implementations through the Gemini NBT callbacks.
    */
   @Overwrite
   default void readFromNbt(CompoundTag tag, RegistryAccess registryLookup) {
      this.gemini$readFromNbt(tag);
   }

   /**
    * @author Gemini
    * @reason Routes legacy component implementations through the Gemini NBT callbacks.
    */
   @Overwrite
   default void writeToNbt(CompoundTag tag, RegistryAccess registryLookup) {
      this.gemini$writeToNbt(tag);
   }
}
