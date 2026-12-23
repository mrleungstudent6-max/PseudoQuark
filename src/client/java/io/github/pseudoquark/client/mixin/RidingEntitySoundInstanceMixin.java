package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(RidingEntitySoundInstance.class)
abstract class RidingEntitySoundInstanceMixin {
	@Shadow
	@Final
	private Entity entity;

	@Inject(method = "tick", at = @At("RETURN"))
	private void pseudoquark$wool(CallbackInfo ci) {
		if (PqSounds.onWool(entity)) ((SoundVolumeAccess) this).pseudoquark$volume(((SoundVolumeAccess) this).pseudoquark$volume() * 0.12F);
	}
}
