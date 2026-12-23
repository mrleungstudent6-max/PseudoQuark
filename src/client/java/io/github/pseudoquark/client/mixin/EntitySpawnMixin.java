package io.github.pseudoquark.client.mixin;

import io.github.pseudoquark.PseudoQuark;
import io.github.pseudoquark.client.PseudoQuarkClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.*;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game only creates its own entities from this packet in this version. */
@Mixin(ClientPacketListener.class)
abstract class EntitySpawnMixin {
	@Shadow
	private ClientLevel level;

	@Inject(method = "handleAddEntity", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"), cancellable = true)
	private void pseudoquark$ours(ClientboundAddEntityPacket packet, CallbackInfo ci) {
		if (!Registry.ENTITY_TYPE.getKey(packet.getType()).getNamespace().equals(PseudoQuark.ID)) return;
		PseudoQuarkClient.spawn(level, packet);
		ci.cancel();
	}
}
