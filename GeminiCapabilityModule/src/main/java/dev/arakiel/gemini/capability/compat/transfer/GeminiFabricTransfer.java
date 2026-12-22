package dev.arakiel.gemini.capability.compat.transfer;

import dev.arakiel.gemini.capability.CapabilityRegistry;
import dev.arakiel.gemini.capability.GeminiCapabilities;
import dev.arakiel.gemini.capability.ItemCapabilityContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GeminiFabricTransfer {
    private static final Set<Item> EXPORTED_ITEM_ITEMS = ConcurrentHashMap.newKeySet();
    private static final Set<Item> EXPORTED_FLUID_ITEMS = ConcurrentHashMap.newKeySet();

    private GeminiFabricTransfer() {
    }

    public static void exportContainedItemStorage(Item item) {
        exportContainedItemStorage(item, GeminiCapabilities.registry());
    }

    public static void exportContainedItemStorage(Item item, CapabilityRegistry registry) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(registry, "registry");
        if (!EXPORTED_ITEM_ITEMS.add(item)) {
            return;
        }
        ItemStorage.ITEM.registerForItems((stack, ignored) ->
                        findItem(registry, new ItemCapabilityContext(stack, null, null)),
                item);
    }

    public static void exportContainedFluidStorage(Item item) {
        exportContainedFluidStorage(item, GeminiCapabilities.registry());
    }

    public static void exportContainedFluidStorage(Item item, CapabilityRegistry registry) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(registry, "registry");
        if (!EXPORTED_FLUID_ITEMS.add(item)) {
            return;
        }
        FluidStorage.ITEM.registerForItems((stack, ignored) ->
                        findFluid(registry, new ItemCapabilityContext(stack, null, null)),
                item);
    }

    public static @Nullable Storage<ItemVariant> findItemStorage(
            CapabilityRegistry registry,
            ItemStack stack,
            @Nullable LivingEntity holder
    ) {
        return findItem(registry, new ItemCapabilityContext(stack, holder, null));
    }

    private static @Nullable Storage<ItemVariant> findItem(
            CapabilityRegistry registry,
            ItemCapabilityContext context
    ) {
        return registry.find(GeminiCapabilities.ITEM_STORAGE, context)
                .map(FabricItemStorageAdapter::new)
                .orElse(null);
    }

    private static @Nullable Storage<FluidVariant> findFluid(
            CapabilityRegistry registry,
            ItemCapabilityContext context
    ) {
        return registry.find(GeminiCapabilities.FLUID_STORAGE, context)
                .map(FabricFluidStorageAdapter::new)
                .orElse(null);
    }
}
