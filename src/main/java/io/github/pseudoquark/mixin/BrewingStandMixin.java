package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BrewingStandBlockEntity.class)
abstract class BrewingStandMixin {
	@Inject(method = "doBrew", at = @At("HEAD"))
	private static void pseudoquark$look(CallbackInfo ci, @Local(argsOnly = true) NonNullList<ItemStack> items, @Share("breath") LocalBooleanRef breath) {
		breath.set(items.get(3).is(Items.DRAGON_BREATH));
	}

	/** The bottle itself is used up by now; the loaders ask for the remainder in different ways, but all keep it in this variable. */
	@ModifyVariable(method = "doBrew", at = @At("STORE"))
	private static ItemStackTemplate pseudoquark$breath(ItemStackTemplate remainder, @Share("breath") LocalBooleanRef breath) {
		return breath.get() && Features.on("utility_recipes") && Features.opt("utility_recipes", "breath_consumes_bottle") != 0 ? null : remainder;
	}
}
