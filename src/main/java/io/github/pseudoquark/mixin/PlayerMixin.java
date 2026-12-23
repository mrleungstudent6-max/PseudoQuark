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
	@ModifyExpressionValue(method = "updatePlayerPose", at = @At(value = "FIELD", ordinal = 0, target = "Lnet/minecraft/world/entity/Pose;CROUCHING:Lnet/minecraft/world/entity/Pose;"))
	private Pose pseudoquark$crawl(Pose original) {
		return BuildingHooks.wantsToCrawl((Player) (Object) this) ? Pose.SWIMMING : original;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void pseudoquark$tick(CallbackInfo ci) {
		TweakHooks.playerTick((Player) (Object) this);
	}
}
