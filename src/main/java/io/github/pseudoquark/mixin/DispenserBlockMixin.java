package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(DispenserBlock.class)
abstract class DispenserBlockMixin {
	@ModifyReturnValue(method = "getDispenseMethods", at = @At("RETURN"))
	private List<DispenseBehavior> pseudoquark$place(List<DispenseBehavior> original, @Local(argsOnly = true) ItemStack stack) {
		return BuildingHooks.dispense(stack, original);
	}
}
