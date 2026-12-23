package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.*;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.pseudoquark.hooks.PistonHooks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonBaseBlock.class)
abstract class PistonBaseBlockMixin {
	@ModifyExpressionValue(method = "isPushable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;isEntityBlock()Z"))
	private static boolean pseudoquark$tileEntities(boolean original, @Local(argsOnly = true) BlockState state) {
		return original && !PistonHooks.movable(state);
	}

	@ModifyExpressionValue(method = "moveBlocks", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;getToPush()Ljava/util/List;"))
	private List<BlockPos> pseudoquark$lift(List<BlockPos> toPush, @Local(argsOnly = true) Level level, @Share("cargo") LocalRef<Map<BlockPos, CompoundTag>> cargo) {
		cargo.set(PistonHooks.lift(level, toPush));
		return toPush;
	}

	@WrapOperation(method = "moveBlocks", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockEntity(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V", ordinal = 0))
	private void pseudoquark$load(Level level, BlockPos pos, BlockEntity be, Operation<Void> op, @Local(argsOnly = true) Direction d, @Local(argsOnly = true) boolean extending, @Share("cargo") LocalRef<Map<BlockPos, CompoundTag>> cargo) {
		CompoundTag tag = cargo.get().get(pos.relative(extending ? d.getOpposite() : d));
		if (tag != null) ((PistonHooks.Cargo) be).pseudoquark$setCargo(tag);
		op.call(level, pos, be);
	}
}
