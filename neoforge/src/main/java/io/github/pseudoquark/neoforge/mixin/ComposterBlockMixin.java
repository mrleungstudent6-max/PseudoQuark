package io.github.pseudoquark.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge asks a data map instead of vanilla's list. */
@Mixin(ComposterBlock.class)
abstract class ComposterBlockMixin {
	@ModifyReturnValue(method = "getValue", at = @At("RETURN"))
	private static float pseudoquark$rotten(float chance, ItemStack item) {
		return chance <= 0 && TweakHooks.ROTTEN.contains(item.getItem()) && TweakHooks.compostRotten() ? 0.3F : chance;
	}
}
