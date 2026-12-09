package dev.arakiel.gemini.component;

import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.Predicate;

public final class ComponentFactoryRegistries {
    private ComponentFactoryRegistries() {
    }

    public interface Entity {
        <C extends Component, E extends net.minecraft.world.entity.Entity> void registerFor(
                Class<E> target,
                ComponentKey<C> key,
                ComponentFactory<E, ? extends C> factory
        );

        <C extends Component, E extends net.minecraft.world.entity.Entity> Entity.Registration<C, E> beginRegistration(
                Class<E> target,
                ComponentKey<C> key
        );

        <C extends RespawnableComponent<? super C>> void registerForPlayers(
                ComponentKey<? super C> key,
                ComponentFactory<Player, C> factory
        );

        <C extends Component, P extends C> void registerForPlayers(
                ComponentKey<C> key,
                ComponentFactory<Player, P> factory,
                RespawnCopyStrategy<? super P> strategy
        );

        interface Registration<C extends Component, E extends net.minecraft.world.entity.Entity> {
            Registration<C, E> filter(Predicate<Class<? extends E>> filter);

            @ApiStatus.Experimental
            Registration<C, E> after(ComponentKey<?> dependency);

            <I extends C> Registration<I, E> impl(Class<I> implementation);

            Registration<C, E> respawnStrategy(RespawnCopyStrategy<? super C> strategy);

            void end(ComponentFactory<E, C> factory);
        }
    }
}
