package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ThrownEnderpearl.class)
abstract class ThrownEnderpearlMixin {
	@ModifyExpressionValue(method = "onHit", at = {
		@At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/entity/projectile/ThrownEnderpearl;position()Lnet/minecraft/world/phys/Vec3;"), // players
		@At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/world/entity/projectile/ThrownEnderpearl;position()Lnet/minecraft/world/phys/Vec3;")})
	private Vec3 pseudoquark$viaduct(Vec3 original, HitResult hit) {
		Level l = ((ThrownEnderpearl) (Object) this).level();
		if (!(hit instanceof BlockHitResult b) || !l.getBlockState(b.getBlockPos()).is(Content.block("myalite_crystal"))) return original;
		Vec3 out = io.github.pseudoquark.world.WorldHooks.follow(l, b.getBlockPos(), l.getRandom());
		return out == null ? original : out;
	}
}
