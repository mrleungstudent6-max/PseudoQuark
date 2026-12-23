package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import io.github.pseudoquark.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Animals whose growth was stopped with a poisonous potato; newer versions have such a switch of their own. */
@Mixin(AgeableMob.class)
abstract class AgeableMobMixin {
	@ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/AgeableMob;getAge()I"))
	private int pseudoquark$noGrowth(int age) {
		return age < 0 && PqAttachments.AGE_LOCKED.get((AgeableMob) (Object) this, false) ? 0 : age;
	}

	@Inject(method = "ageUp(IZ)V", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$noFeeding(int seconds, boolean forced, CallbackInfo ci) {
		if (PqAttachments.AGE_LOCKED.get((AgeableMob) (Object) this, false)) ci.cancel();
	}
}
