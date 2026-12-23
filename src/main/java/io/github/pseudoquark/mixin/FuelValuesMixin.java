package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.world.level.block.entity.FuelValues;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FuelValues.class)
abstract class FuelValuesMixin {
	@ModifyExpressionValue(method = "vanillaBurnTimes(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/world/flag/FeatureFlagSet;I)Lnet/minecraft/world/level/block/entity/FuelValues;", at = @At(value = "NEW", target = "net/minecraft/world/level/block/entity/FuelValues$Builder"))
	private static FuelValues.Builder pseudoquark$ours(FuelValues.Builder fuels) {
		TweakHooks.fuels(fuels::add);
		return fuels;
	}
}
