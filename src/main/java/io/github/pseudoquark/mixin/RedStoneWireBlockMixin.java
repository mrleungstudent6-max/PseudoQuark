package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.block.RandomizerBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RedStoneWireBlock.class)
abstract class RedStoneWireBlockMixin {
	@ModifyReturnValue(method = "shouldConnectTo(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z", at = @At("RETURN"))
	private static boolean pseudoquark$randomizer(boolean original, @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) Direction direction) {
		return state.getBlock() instanceof RandomizerBlock ? RandomizerBlock.wireConnects(state, direction) : original;
	}
}
