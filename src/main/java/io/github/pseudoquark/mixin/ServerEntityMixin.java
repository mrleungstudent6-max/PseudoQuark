package io.github.pseudoquark.mixin;

import io.github.pseudoquark.*;
import io.github.pseudoquark.platform.Platform;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extra entity state is not synced by the loader in this version, so whoever starts seeing a dyed frame is told its colour. */
@Mixin(ServerEntity.class)
abstract class ServerEntityMixin {
	@Shadow
	@Final
	private Entity entity;

	@Inject(method = "addPairing", at = @At("TAIL"))
	private void pseudoquark$colour(ServerPlayer player, CallbackInfo ci) {
		if (PqAttachments.FRAME_COLOR.get(entity) != null) Platform.send(player, Net.FrameColor.of(entity));
	}
}
