package io.github.pseudoquark.mixin;

import net.minecraft.core.HolderLookup;
import io.github.pseudoquark.hooks.PistonHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
	private void pseudoquark$save(CompoundTag out, HolderLookup.Provider r, CallbackInfo ci) {
		if (pseudoquark$cargo != null) out.put("pseudoquark:cargo", pseudoquark$cargo);
	}

	@Inject(method = "loadAdditional", at = @At("TAIL"))
	private void pseudoquark$load(CompoundTag in, HolderLookup.Provider r, CallbackInfo ci) {
		pseudoquark$cargo = in.contains("pseudoquark:cargo") ? in.getCompound("pseudoquark:cargo") : null;
	}
}
