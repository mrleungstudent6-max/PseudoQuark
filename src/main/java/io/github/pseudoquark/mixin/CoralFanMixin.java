package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BaseCoralPlantTypeBlock.class)
abstract class CoralFanMixin {
	@Unique
	private static boolean pseudoquark$onCactus(BlockState s, BlockGetter level, BlockPos pos) {
		if (!Features.on("coral_on_cactus") || !(s.getBlock() instanceof BaseCoralFanBlock)) return false;
		Direction side = s.getBlock() instanceof BaseCoralWallFanBlock ? s.getValue(BaseCoralWallFanBlock.FACING).getOpposite() : Direction.DOWN;
		return level.getBlockState(pos.relative(side)).is(Blocks.CACTUS);
	}

	@ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
	private boolean pseudoquark$stand(boolean original, BlockState state, LevelReader level, BlockPos pos) {
		return original || pseudoquark$onCactus(state, level, pos);
	}

	@ModifyReturnValue(method = "scanForWater", at = @At("RETURN"))
	private static boolean pseudoquark$live(boolean original, BlockState state, BlockGetter level, BlockPos pos) {
		return original || pseudoquark$onCactus(state, level, pos);
	}
}
