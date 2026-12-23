package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@ModifyReturnValue(method = "getPlacementState", at = @At("RETURN"))
	private BlockState pseudoquark$lock(BlockState original, BlockPlaceContext context) {
		if (original == null) return null;
		Placement.Lock lock = Placement.get(context.getPlayer());
		if (lock == null) return original;
		BlockState locked = Placement.apply(original, lock);
		return locked == original || locked.canSurvive(context.getLevel(), context.getClickedPos()) ? locked : original;
	}
}
