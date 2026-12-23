package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.Features;
import io.github.pseudoquark.platform.Platform;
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
	private boolean addBlockLine(BlockPos start, Direction direction) {
		throw new AssertionError();
	}

	/** Every pushed block is asked for branches, because a chain may hang on any of them. Forge asks the block itself, the others a method here. */
	@ModifyExpressionValue(method = {"resolve", "addBlockLine"}, require = 0, at = {
		@At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;isSticky(Lnet/minecraft/world/level/block/state/BlockState;)Z"),
		@At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isStickyBlock()Z")})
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
		if (!Platform.sticky(level.getBlockState(from))) cir.setReturnValue(true);
	}

	@WrapOperation(method = "addBlockLine", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;canStickToEachOther(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean pseudoquark$chainBehind(BlockState front, BlockState back, Operation<Boolean> op, @Local(ordinal = 1) BlockPos pos) {
		return Platform.sticky(front) && op.call(front, back) || PistonHooks.chained(level, pos, pos.relative(pushDirection));
	}

	/** The same on Forge, which asks both blocks: first the front one, then the back one. */
	@WrapOperation(method = "addBlockLine", require = 0, at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/level/block/state/BlockState;canStickTo(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean pseudoquark$chainFront(BlockState front, BlockState back, Operation<Boolean> op, @Local(ordinal = 1) BlockPos pos) {
		return Platform.sticky(front) && op.call(front, back) || PistonHooks.chained(level, pos, pos.relative(pushDirection));
	}

	@WrapOperation(method = "addBlockLine", require = 0, at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/level/block/state/BlockState;canStickTo(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean pseudoquark$chainBack(BlockState back, BlockState front, Operation<Boolean> op, @Local(ordinal = 1) BlockPos pos) {
		return op.call(back, front) || PistonHooks.chained(level, pos, pos.relative(pushDirection));
	}

	@ModifyExpressionValue(method = "addBlockLine", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getPistonPushReaction()Lnet/minecraft/world/level/material/PushReaction;"))
	private PushReaction pseudoquark$rod(PushReaction original, @Local(ordinal = 1) BlockPos pos) {
		return PistonHooks.drills(level, pos, pushDirection) ? PushReaction.DESTROY : original;
	}
}
