package io.github.pseudoquark.fabric.mixin;

import io.github.pseudoquark.platform.Hooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Players die in a way of their own. */
@Mixin(ServerPlayer.class)
abstract class PlayerDeathMixin {
	@Inject(method = "die", at = @At("TAIL"))
	private void pseudoquark$died(DamageSource source, CallbackInfo ci) {
		Hooks.fire(Hooks.DEATH, (LivingEntity) (Object) this, source);
	}
}
