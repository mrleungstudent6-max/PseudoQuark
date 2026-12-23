package io.github.pseudoquark.forgelike.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enchantment.class)
abstract class EnchantmentMixin {
	@ModifyReturnValue(method = {"isSupportedItem", "canEnchant"}, at = @At("RETURN"))
	private boolean pseudoquark$alsoTakes(boolean fits, @Local(argsOnly = true) ItemStack stack) {
		return fits || ToolHooks.alsoTakes(stack, (Enchantment) (Object) this);
	}
}
