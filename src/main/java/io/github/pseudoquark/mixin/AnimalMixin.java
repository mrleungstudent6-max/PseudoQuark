package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Animal.class)
abstract class AnimalMixin extends AgeableMob {
	AnimalMixin(EntityType<? extends AgeableMob> type, Level level) {
		super(type, level);
	}

	/** Animals fed by a trough breed without producing experience. */
	@WrapOperation(method = "finalizeSpawnChildFromBreeding", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean pseudoquark$noTroughXp(ServerLevel level, Entity orb, Operation<Boolean> op, @Local(argsOnly = true) Animal partner) {
		boolean fed = PqAttachments.TROUGH_FED.get(this, false) | PqAttachments.TROUGH_FED.get(partner, false);
		PqAttachments.TROUGH_FED.set(this, null);
		PqAttachments.TROUGH_FED.set(partner, null);
		return !fed && op.call(level, orb);
	}

	@Inject(method = "spawnChildFromBreeding", at = @At("TAIL"))
	private void pseudoquark$litter(ServerLevel level, Animal partner, CallbackInfo ci) {
		TweakHooks.extraPiglets(level, (Animal) (Object) this, partner);
	}
}
