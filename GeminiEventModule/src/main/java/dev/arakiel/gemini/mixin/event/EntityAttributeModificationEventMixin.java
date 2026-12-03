package dev.arakiel.gemini.mixin.event;

import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.entity.EntityAttributeModificationEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(DefaultAttributes.class)
public abstract class EntityAttributeModificationEventMixin {
    @Shadow
    @Mutable
    private static Map<EntityType<?>, AttributeSupplier> SUPPLIERS;

    @Unique
    private static boolean gemini$attributesPosted;

    @Inject(method = "getSupplier", at = @At("HEAD"))
    private static void gemini$modifyAttributes(
            EntityType<? extends LivingEntity> type,
            CallbackInfoReturnable<AttributeSupplier> callback
    ) {
        if (gemini$attributesPosted || SUPPLIERS == null) {
            return;
        }
        gemini$buildModifiedSuppliers();
    }

    @Unique
    private static synchronized void gemini$buildModifiedSuppliers() {
        if (gemini$attributesPosted || SUPPLIERS == null) {
            return;
        }
        Map<EntityType<?>, AttributeSupplier.Builder> builders = new HashMap<>();
        SUPPLIERS.forEach((entityType, supplier) ->
                builders.put(entityType, gemini$copyBuilder(supplier)));
        EntityAttributeModificationEvent event = new EntityAttributeModificationEvent(builders);
        GeminiEvents.post(event);
        Map<EntityType<?>, AttributeSupplier> modified = new HashMap<>();
        builders.forEach((entityType, builder) ->
                modified.put(entityType, builder.build()));
        SUPPLIERS = modified;
        gemini$attributesPosted = true;
    }

    @Unique
    private static AttributeSupplier.Builder gemini$copyBuilder(AttributeSupplier supplier) {
        AttributeSupplier.Builder builder = new AttributeSupplier.Builder();
        ((AttributeSupplierAccessor) supplier).gemini$getInstances()
                .forEach((attribute, instance) -> builder.add(attribute, instance.getBaseValue()));
        return builder;
    }
}
