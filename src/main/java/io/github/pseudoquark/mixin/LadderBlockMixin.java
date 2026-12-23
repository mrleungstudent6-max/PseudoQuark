package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LadderBlock.class)
abstract class LadderBlockMixin {
	@ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
	private boolean pseudoquark$hang(boolean original, BlockState state, LevelReader level, BlockPos pos) {
		return original || BuildingHooks.hangs(state, level, pos);
	}

	@Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$drop(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction d, BlockPos np, BlockState ns, RandomSource random, CallbackInfoReturnable<BlockState> cir) {
		if (d == Direction.UP && !state.canSurvive(level, pos)) cir.setReturnValue(Blocks.AIR.defaultBlockState());
	}
}
