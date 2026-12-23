package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.Features;
import io.github.pseudoquark.hooks.PistonHooks;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonStructureResolver.class)
abstract class PistonStructureResolverMixin {
	@Shadow
	@Final
	private Level level;
	@Shadow
	@Final
	private Direction pushDirection;

	@Shadow
	private static boolean isSticky(BlockState state) {
		throw new AssertionError();
	}

	@Shadow
	private static boolean canStickToEachOther(BlockState a, BlockState b) {
		throw new AssertionError();
	}

	@Shadow
	private boolean addBlockLine(BlockPos start, Direction direction) {
		throw new AssertionError();
	}

	/** Every pushed block is asked for branches, because a chain may hang on any of them. */
	@ModifyExpressionValue(method = {"resolve", "addBlockLine"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;isSticky(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean pseudoquark$askAll(boolean original) {
		return original || Features.on("chains_connect_blocks");
	}

	@Inject(method = "addBranchingBlocks", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$chainBranches(BlockPos from, CallbackInfoReturnable<Boolean> cir) {
		for (Direction d : Direction.values()) {
			if (d.getAxis() != pushDirection.getAxis() && PistonHooks.chained(level, from, from.relative(d)) && !addBlockLine(from.relative(d), d)) {
				cir.setReturnValue(false);
				return;
			}
		}
		if (!isSticky(level.getBlockState(from))) cir.setReturnValue(true);
	}

	@WrapOperation(method = "addBlockLine", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;canStickToEachOther(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean pseudoquark$chainBehind(BlockState front, BlockState back, Operation<Boolean> op, @Local(ordinal = 1) BlockPos pos) {
		return isSticky(front) && op.call(front, back) || PistonHooks.chained(level, pos, pos.relative(pushDirection));
	}

	@ModifyExpressionValue(method = "addBlockLine", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getPistonPushReaction()Lnet/minecraft/world/level/material/PushReaction;"))
	private PushReaction pseudoquark$rod(PushReaction original, @Local(ordinal = 1) BlockPos pos) {
		return PistonHooks.drills(level, pos, pushDirection) ? PushReaction.POPPED : original;
	}
}
