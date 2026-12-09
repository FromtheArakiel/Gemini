package dev.arakiel.gemini.component;

import net.minecraft.core.RegistryAccess;

public interface CopyableComponent<C extends Component> extends Component {
   void copyFrom(C var1, RegistryAccess var2);
}
