package io.github.pseudoquark.fabric.mixin;

import io.github.pseudoquark.platform.Hooks;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric API has no events for players coming and going in this version. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
	@Inject(method = "placeNewPlayer", at = @At("TAIL"))
	private void pseudoquark$join(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
		Hooks.fire(Hooks.JOIN, player);
	}

	@Inject(method = "remove", at = @At("HEAD"))
	private void pseudoquark$leave(ServerPlayer player, CallbackInfo ci) {
		Hooks.fire(Hooks.LEAVE, player);
	}
}
