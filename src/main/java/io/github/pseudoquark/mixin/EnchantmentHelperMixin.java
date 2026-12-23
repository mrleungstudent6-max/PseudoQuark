package io.github.pseudoquark.mixin;

import net.minecraft.nbt.ListTag;
import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@ModifyExpressionValue(method = {"getItemEnchantmentLevel", "runIterationOnItem"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getEnchantmentTags()Lnet/minecraft/nbt/ListTag;"))
	private static ListTag pseudoquark$gold(ListTag original, @Local(argsOnly = true) ItemStack stack) {
		return TweakHooks.builtIn(stack, original);
	}

	@ModifyExpressionValue(method = "getAvailableEnchantmentResults", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentCategory;canEnchant(Lnet/minecraft/world/item/Item;)Z"))
	private static boolean pseudoquark$table(boolean original, @Local(argsOnly = true) ItemStack stack, @Local Enchantment enchantment) {
		return original || ToolHooks.alsoTakes(stack, enchantment);
	}
}
