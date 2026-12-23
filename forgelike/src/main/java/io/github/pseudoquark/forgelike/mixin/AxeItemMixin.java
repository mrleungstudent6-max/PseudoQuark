package io.github.pseudoquark.forgelike.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.platform.Stripping;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AxeItem.class)
abstract class AxeItemMixin {
	@ModifyReturnValue(method = "getAxeStrippingState", at = @At("RETURN"))
	private static BlockState pseudoquark$strip(BlockState r, @Local(argsOnly = true) BlockState from) {
		return r == null ? Stripping.stripped(from) : r;
	}
}
