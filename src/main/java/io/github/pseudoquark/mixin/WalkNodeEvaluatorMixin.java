package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(WalkNodeEvaluator.class)
abstract class WalkNodeEvaluatorMixin extends NodeEvaluator {
	@ModifyReturnValue(method = "getPathType(Lnet/minecraft/world/level/pathfinder/PathfindingContext;III)Lnet/minecraft/world/level/pathfinder/PathType;", at = @At("RETURN"))
	private PathType pseudoquark$avoid(PathType original, PathfindingContext context, int x, int y, int z) {
		return mob != null && original != PathType.BLOCKED && BuildingHooks.avoids(mob, context.level().getBlockState(new BlockPos(x, y - 1, z))) ? PathType.BLOCKED : original;
	}
}
