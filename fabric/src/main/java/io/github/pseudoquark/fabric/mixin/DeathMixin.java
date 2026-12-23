package io.github.pseudoquark.fabric.mixin;

import io.github.pseudoquark.platform.Hooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric API has no event for this in this version. */
@Mixin(LivingEntity.class)
abstract class DeathMixin {
	@Inject(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;broadcastEntityEvent(Lnet/minecraft/world/entity/Entity;B)V"))
	private void pseudoquark$died(DamageSource source, CallbackInfo ci) {
		if (!((LivingEntity) (Object) this).level.isClientSide()) Hooks.fire(Hooks.DEATH, (LivingEntity) (Object) this, source);
	}
}
