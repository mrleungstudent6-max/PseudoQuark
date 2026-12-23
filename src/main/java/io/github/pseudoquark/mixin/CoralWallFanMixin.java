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

@Mixin(BaseCoralWallFanBlock.class)
abstract class CoralWallFanMixin {
	@ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
	private boolean pseudoquark$cactus(boolean original, BlockState state, LevelReader level, BlockPos pos) {
		return original || Features.on("coral_on_cactus") && level.getBlockState(pos.relative(state.getValue(BaseCoralWallFanBlock.FACING).getOpposite())).is(Blocks.CACTUS);
	}
}
