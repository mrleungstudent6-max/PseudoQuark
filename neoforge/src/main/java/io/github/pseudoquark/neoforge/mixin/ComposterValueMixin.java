package io.github.pseudoquark.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ComposterBlock.class)
abstract class ComposterValueMixin {
	@ModifyReturnValue(method = "getValue", at = @At("RETURN"), remap = false)
	private static float pseudoquark$scraps(float chance, @Local(argsOnly = true) ItemStack item) {
		return TweakHooks.composts(item.getItem()) ? Math.max(TweakHooks.COMPOST_CHANCE, chance) : chance;
	}
}
