package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(VegetationBlock.class)
abstract class VegetationBlockMixin {
	@Shadow
	protected abstract boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos);

	@ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
	private boolean pseudoquark$float(boolean original, BlockState state, LevelReader level, BlockPos pos) {
		return original || TweakHooks.floats((Block) (Object) this, level, pos.below())
			// what grows on dirt grows on hedges as well
			|| level.getBlockState(pos.below()).is(io.github.pseudoquark.block.SimpleBlocks.Hedge.HEDGES) && mayPlaceOn(Blocks.DIRT.defaultBlockState(), level, pos.below());
	}
}
