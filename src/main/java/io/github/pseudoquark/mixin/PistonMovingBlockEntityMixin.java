package io.github.pseudoquark.mixin;

import io.github.pseudoquark.hooks.PistonHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PistonMovingBlockEntity.class)
abstract class PistonMovingBlockEntityMixin extends BlockEntity implements PistonHooks.Cargo {
	@Shadow
	private BlockState movedState;
	@Unique
	private CompoundTag pseudoquark$cargo;

	PistonMovingBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void pseudoquark$setCargo(CompoundTag tag) {
		pseudoquark$cargo = tag;
	}

	@Unique
	private void pseudoquark$land(Level level) {
		if (pseudoquark$cargo == null || !isRemoved()) return;
		CompoundTag tag = pseudoquark$cargo;
		pseudoquark$cargo = null;
		PistonHooks.land(level, worldPosition, movedState, tag);
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private static void pseudoquark$tick(Level level, BlockPos pos, BlockState state, PistonMovingBlockEntity self, CallbackInfo ci) {
		((PistonMovingBlockEntityMixin) (Object) self).pseudoquark$land(level);
	}

	@Inject(method = "finalTick", at = @At("RETURN"))
	private void pseudoquark$finalTick(CallbackInfo ci) {
		if (level != null) pseudoquark$land(level);
	}

	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void pseudoquark$save(ValueOutput out, CallbackInfo ci) {
		if (pseudoquark$cargo != null) out.store("pseudoquark:cargo", CompoundTag.CODEC, pseudoquark$cargo);
	}

	@Inject(method = "loadAdditional", at = @At("TAIL"))
	private void pseudoquark$load(ValueInput in, CallbackInfo ci) {
		pseudoquark$cargo = in.read("pseudoquark:cargo", CompoundTag.CODEC).orElse(null);
	}
}
