package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Pig.class)
abstract class PigMixin {
	@ModifyReturnValue(method = "isFood", at = @At("RETURN"))
	private boolean pseudoquark$golden(boolean original, ItemStack stack) {
		return original || stack.getItem() == Items.GOLDEN_CARROT && Features.on("pig_litters");
	}
}
