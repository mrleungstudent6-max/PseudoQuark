package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.hooks.ToolHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enchantment.class)
abstract class EnchantmentMixin {
	@ModifyReturnValue(method = "canEnchant", at = @At("RETURN"))
	private boolean pseudoquark$anvil(boolean original, ItemStack stack) {
		return original || ToolHooks.alsoTakes(stack, (Enchantment) (Object) this);
	}
}
