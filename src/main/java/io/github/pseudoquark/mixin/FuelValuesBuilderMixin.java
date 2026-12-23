package io.github.pseudoquark.mixin;

import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.world.level.block.entity.FuelValues;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FuelValues.Builder.class)
abstract class FuelValuesBuilderMixin {
	@Inject(method = "build", at = @At("HEAD"))
	private void pseudoquark$fuels(CallbackInfoReturnable<FuelValues> cir) {
		TweakHooks.fuels(((FuelValues.Builder) (Object) this)::add);
	}
}
