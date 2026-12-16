package dev.arakiel.gemini.component;

import java.util.Collection;
import java.util.Collections;
import net.minecraft.resources.Identifier;

public interface StaticComponentInitializer {
   default Collection<Identifier> getSupportedComponentKeys() {
      return Collections.emptySet();
   }

   default void finalizeStaticBootstrap() {
   }
}
