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
	@Inject(method = "onHit", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/projectile/ThrownEnderpearl;removed:Z"))
	private void pseudoquark$viaduct(HitResult hit, CallbackInfo ci) {
		ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
		Level l = self.level;
		if (l.isClientSide() || !(hit instanceof BlockHitResult b) || !l.getBlockState(b.getBlockPos()).is(Content.block("myalite_crystal"))) return;
		// the thrower goes wherever the pearl is
		Vec3 out = io.github.pseudoquark.world.WorldHooks.follow(l, b.getBlockPos(), l.getRandom());
		if (out != null) self.setPos(out.x, out.y, out.z);
	}
}
