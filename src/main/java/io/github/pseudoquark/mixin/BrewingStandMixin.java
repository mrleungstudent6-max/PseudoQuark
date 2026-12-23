package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BrewingStandBlockEntity.class)
abstract class BrewingStandMixin {
	/** Read before the bottle itself is used up; the loaders ask for the remainder in different ways, but all keep it in this variable. */
	@ModifyVariable(method = "doBrew", at = @At("STORE"))
	private static ItemStackTemplate pseudoquark$breath(ItemStackTemplate remainder, @Local(argsOnly = true) NonNullList<ItemStack> items) {
		return items.get(3).is(Items.DRAGON_BREATH) && Features.on("utility_recipes") && Features.opt("utility_recipes", "breath_consumes_bottle") != 0 ? null : remainder;
	}
}
