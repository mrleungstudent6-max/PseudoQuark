package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	@Unique
	private static boolean pseudoquark$ambience(SoundEvent s) {
		return s.getLocation().getNamespace().equals(PseudoQuark.ID);
	}

	/** Ambience discs loop without a gap and stay out of the "now playing" display. */
	@WrapOperation(method = "playStreamingMusic", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;forRecord(Lnet/minecraft/sounds/SoundEvent;DDD)Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;"))
	private SimpleSoundInstance pseudoquark$loop(SoundEvent sound, double x, double y, double z, Operation<SimpleSoundInstance> op) {
		return pseudoquark$ambience(sound) ? new SimpleSoundInstance(sound.getLocation(), SoundSource.RECORDS, 2, 1, SoundInstance.createUnseededRandom(), true, 0, SoundInstance.Attenuation.LINEAR, x, y, z, false) : op.call(sound, x, y, z);
	}

	@WrapWithCondition(method = "playStreamingMusic", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setNowPlaying(Lnet/minecraft/network/chat/Component;)V"))
	private boolean pseudoquark$quiet(Gui gui, Component text, SoundEvent sound) {
		return !pseudoquark$ambience(sound);
	}
}
