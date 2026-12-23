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
	/** Dragon's breath is the only ingredient that leaves a bottle; the loaders ask for the remainder in different ways, but all keep it in this variable. */
	@ModifyVariable(method = "doBrew", at = @At("STORE"), ordinal = 1)
	private static ItemStack pseudoquark$breath(ItemStack remainder) {
		return remainder.getItem() == Items.GLASS_BOTTLE && Features.on("utility_recipes") && Features.opt("utility_recipes", "breath_consumes_bottle") != 0 ? ItemStack.EMPTY : remainder;
	}
}
