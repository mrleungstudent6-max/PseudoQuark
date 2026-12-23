package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.SeatEntity;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "dismountsUnderwater", at = @At("RETURN"))
	private boolean pseudoquark$stay(boolean original) {
		return original && !((Object) this instanceof AbstractHorse && Features.on("swimming_horses"));
	}

	/** Vanilla silently refuses vehicles that are never saved; stool seats and players with a chicken on the head are the exceptions. */
	@ModifyExpressionValue(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
	private boolean pseudoquark$head(boolean original, Entity vehicle) {
		return original || vehicle instanceof SeatEntity || (Object) this instanceof Chicken && vehicle instanceof Player && Features.on("grab_chickens");
	}
}
