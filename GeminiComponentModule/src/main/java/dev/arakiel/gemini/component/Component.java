package dev.arakiel.gemini.component;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Contract;

public interface Component {
   @Contract(
      mutates = "this"
   )
   void readFromNbt(CompoundTag var1, RegistryAccess var2);

   @Contract(
      mutates = "param1"
   )
   void writeToNbt(CompoundTag var1, RegistryAccess var2);
}
