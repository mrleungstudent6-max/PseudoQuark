package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ArmorStandItem;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ArmorStandItem.class)
abstract class ArmorStandItemMixin {
	@ModifyArg(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
	private Entity pseudoquark$arms(Entity stand) {
		if (Features.on("armed_armor_stands")) ((ArmorStand) stand).setShowArms(true);
		return stand;
	}
}
