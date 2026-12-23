package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Player.class)
abstract class PlayerMixin {
	@ModifyReturnValue(method = "getDesiredPose", at = @At("RETURN"))
	private Pose pseudoquark$crawl(Pose original) {
		return original == Pose.CROUCHING && BuildingHooks.wantsToCrawl((Player) (Object) this) ? Pose.SWIMMING : original;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void pseudoquark$tick(CallbackInfo ci) {
		TweakHooks.playerTick((Player) (Object) this);
	}
}
