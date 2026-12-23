package io.github.pseudoquark.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.world.level.block.entity.FuelValues;
import net.neoforged.neoforge.common.DataMapHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge fills the fuel table from a data map instead of vanilla's list. */
@Mixin(DataMapHooks.class)
abstract class DataMapHooksMixin {
	@WrapOperation(method = "populateFuelValues", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/FuelValues$Builder;build()Lnet/minecraft/world/level/block/entity/FuelValues;"))
	private static FuelValues pseudoquark$ours(FuelValues.Builder fuels, Operation<FuelValues> op) {
		TweakHooks.fuels(fuels::add);
		return op.call(fuels);
	}
}
