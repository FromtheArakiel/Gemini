package dev.arakiel.gemini.component;

import dev.arakiel.gemini.component.internal.base.ComponentRegistrationInitializer;
import dev.arakiel.gemini.component.internal.entity.GeminiEntityComponents;
import dev.arakiel.gemini.component.internal.entity.SwitchablePlayerEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityComponentContractTest {
    @Test
    void entityRegistryExposesRegistrationAndRespawnApi() throws Exception {
        Class<?> registry = ComponentFactoryRegistries.Entity.class;
        assertTrue(registry.isInterface());
        registry.getMethod(
                "registerFor",
                Class.class,
                ComponentKey.class,
                ComponentFactory.class
        );
        registry.getMethod("beginRegistration", Class.class, ComponentKey.class);
        assertTrue(registry.getMethod(
                "registerForPlayers",
                ComponentKey.class,
                ComponentFactory.class,
                RespawnCopyStrategy.class
        ).getParameterCount() == 3);

        Class<?> registration = ComponentFactoryRegistries.Entity.Registration.class;
        registration.getMethod("filter", java.util.function.Predicate.class);
        registration.getMethod("after", ComponentKey.class);
        registration.getMethod("impl", Class.class);
        registration.getMethod("respawnStrategy", RespawnCopyStrategy.class);
        registration.getMethod("end", ComponentFactory.class);
    }

    @Test
    void entityInitializerAndSwitchablePlayerContractsArePresent() throws Exception {
        assertTrue(ComponentRegistrationInitializer.class.isAssignableFrom(
                ComponentInitializers.Entity.class
        ));
        Method mark = SwitchablePlayerEntity.class.getMethod("gemini$markAsSwitchingCharacter");
        Method query = SwitchablePlayerEntity.class.getMethod("gemini$isSwitchingCharacter");
        assertEquals(void.class, mark.getReturnType());
        assertEquals(boolean.class, query.getReturnType());
    }

    @Test
    void entitySyncChannelsKeepTheExpectedIdentifiers() {
        assertEquals(
                Identifier.fromNamespaceAndPath("gemini", "entity_sync"),
                GeminiEntityComponents.PACKET_ID.id()
        );
        assertEquals(
                Identifier.fromNamespaceAndPath("gemini", "player_message_c2s"),
                GeminiEntityComponents.C2S_SELF_PACKET_ID.id()
        );
    }

    @Test
    void respawnStrategiesOnlyCopyWhenTheirPredicateMatches() {
        CounterComponent original = new CounterComponent();
        original.value = 9;
        CounterComponent target = new CounterComponent();

        RespawnCopyStrategy.CHARACTER.copyForRespawn(
                original,
                target,
                RegistryAccess.EMPTY,
                false,
                false,
                false
        );
        assertEquals(0, target.value);

        RespawnCopyStrategy.CHARACTER.copyForRespawn(
                original,
                target,
                RegistryAccess.EMPTY,
                false,
                false,
                true
        );
        assertEquals(9, target.value);

        target.value = 0;
        RespawnCopyStrategy.INVENTORY.copyForRespawn(
                original,
                target,
                RegistryAccess.EMPTY,
                false,
                true,
                false
        );
        assertEquals(9, target.value);
    }

    private static final class CounterComponent implements Component {
        private int value;

        @Override
        public void readFromNbt(CompoundTag tag, HolderLookup.Provider registries) {
            this.value = tag.getIntOr("value", 0);
        }

        @Override
        public void writeToNbt(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("value", this.value);
        }
    }
}
