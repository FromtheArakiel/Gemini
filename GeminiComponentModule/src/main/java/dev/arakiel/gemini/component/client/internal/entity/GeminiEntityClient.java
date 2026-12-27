package dev.arakiel.gemini.component.client.internal.entity;

import dev.arakiel.gemini.component.Component;
import dev.arakiel.gemini.component.ComponentProvider;
import dev.arakiel.gemini.component.client.internal.network.ComponentClientInternals;
import dev.arakiel.gemini.component.internal.entity.GeminiEntityComponents;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.Load;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.Unload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;

public final class GeminiEntityClient {
   public static void initClient() {
      if (FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1")) {
         ComponentClientInternals.registerComponentSync(
            GeminiEntityComponents.PACKET_ID,
            (payload, ctx) -> {
               ClientLevel level = ctx.client().level;
               if (level == null) {
                  return Optional.empty();
               }
               return payload.componentKey()
                     .flatMap(
                        key -> (Optional<? extends Component>)key.maybeGet(level.getEntity((Integer)payload.targetData()))
                     );
            }
         );
      }

      if (FabricLoader.getInstance().isModLoaded("fabric-lifecycle-events-v1")) {
         ClientEntityEvents.ENTITY_LOAD.register((Load)(entity, world) -> ((ComponentProvider)entity).gemini$getComponentContainer().onClientLoad());
         ClientEntityEvents.ENTITY_UNLOAD.register((Unload)(entity, world) -> ((ComponentProvider)entity).gemini$getComponentContainer().onClientUnload());
      }
   }
}
