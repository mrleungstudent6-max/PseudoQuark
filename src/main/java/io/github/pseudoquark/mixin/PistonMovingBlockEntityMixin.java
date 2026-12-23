package io.github.pseudoquark.mixin;

import io.github.pseudoquark.hooks.PistonHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(PistonMovingBlockEntity.class)
abstract class PistonMovingBlockEntityMixin extends BlockEntity implements PistonHooks.Cargo {
	@Shadow
	private BlockState movedState;
	@Unique
	private CompoundTag pseudoquark$cargo;

	PistonMovingBlockEntityMixin(BlockEntityType<?> type) {
		super(type);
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
	private void pseudoquark$tick(CallbackInfo ci) {
		pseudoquark$land(level);
	}

	@Inject(method = "finalTick", at = @At("RETURN"))
	private void pseudoquark$finalTick(CallbackInfo ci) {
		if (level != null) pseudoquark$land(level);
	}

	@Inject(method = "save", at = @At("RETURN"))
	private void pseudoquark$save(CompoundTag out, CallbackInfoReturnable<CompoundTag> cir) {
		if (pseudoquark$cargo != null) out.put("pseudoquark:cargo", pseudoquark$cargo);
	}

	@Inject(method = "load", at = @At("TAIL"))
	private void pseudoquark$load(BlockState state, CompoundTag in, CallbackInfo ci) {
		pseudoquark$cargo = in.contains("pseudoquark:cargo") ? in.getCompound("pseudoquark:cargo") : null;
	}
}
