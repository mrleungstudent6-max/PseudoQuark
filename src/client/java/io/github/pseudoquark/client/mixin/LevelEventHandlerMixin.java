package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LevelEventHandler.class)
abstract class LevelEventHandlerMixin {
	@Unique
	private static boolean pseudoquark$ambience(SoundEvent s) {
		return s.location().getNamespace().equals(PseudoQuark.ID);
	}

	/** Ambience discs loop without a gap and stay out of the "now playing" display. */
	@WrapOperation(method = "playJukeboxSong", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;forJukeboxSong(Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;"))
	private SimpleSoundInstance pseudoquark$loop(SoundEvent sound, Vec3 pos, Operation<SimpleSoundInstance> op) {
		return pseudoquark$ambience(sound) ? new SimpleSoundInstance(sound.location(), SoundSource.RECORDS, 2, 1, SoundInstance.createUnseededRandom(), true, 0, SoundInstance.Attenuation.LINEAR, pos.x, pos.y, pos.z, false) : op.call(sound, pos);
	}

	@WrapWithCondition(method = "playJukeboxSong", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;setNowPlaying(Lnet/minecraft/network/chat/Component;)V"))
	private boolean pseudoquark$quiet(Hud hud, Component text, Holder<JukeboxSong> song) {
		return !pseudoquark$ambience(song.value().soundEvent().value());
	}
}
