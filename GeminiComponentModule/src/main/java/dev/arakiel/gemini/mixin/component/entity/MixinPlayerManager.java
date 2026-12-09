package dev.arakiel.gemini.mixin.component.entity;

import dev.arakiel.gemini.component.ComponentCallbacks;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerList.class})
public abstract class MixinPlayerManager {
   @Inject(
      method = {"placeNewPlayer"},
      at = {@At("RETURN")}
   )
   private void gemini$onPlayerLogIn(Connection connection, ServerPlayer player, CallbackInfo ci) {
      ((ComponentCallbacks.PlayerSync)ComponentCallbacks.PlayerSync.EVENT.invoker()).onPlayerSync(player);
   }

   @Inject(
      method = {"sendAllPlayerInfo"},
      at = {@At("RETURN")}
   )
   private void gemini$sendPlayerStatus(ServerPlayer player, CallbackInfo info) {
      ((ComponentCallbacks.PlayerSync)ComponentCallbacks.PlayerSync.EVENT.invoker()).onPlayerSync(player);
   }

   @Inject(
      method = {"respawn"},
      at = {@At("RETURN")}
   )
   private void gemini$respawnPlayer(ServerPlayer player, boolean alive, CallbackInfoReturnable<ServerPlayer> cir) {
      ((ComponentCallbacks.PlayerSync)ComponentCallbacks.PlayerSync.EVENT.invoker()).onPlayerSync((ServerPlayer)cir.getReturnValue());
   }
}
