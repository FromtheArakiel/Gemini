package dev.arakiel.gemini.component;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public abstract class ConditionalToken {
    public boolean tick(Player player) {
        return false;
    }

    public boolean retainOnDeath(Player player) {
        return false;
    }

    public void readFromNbt(CompoundTag tag, RegistryAccess registries) {
    }

    public void writeToNbt(CompoundTag tag, RegistryAccess registries) {
    }
}
