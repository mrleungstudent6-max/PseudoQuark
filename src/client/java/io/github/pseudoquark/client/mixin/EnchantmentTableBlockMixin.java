package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import io.github.pseudoquark.hooks.BuildingHooks;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The letters flying from the shelves to the table. */
@Mixin(EnchantmentTableBlock.class)
abstract class EnchantmentTableBlockMixin {
	@WrapOperation(method = "animateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
	private boolean pseudoquark$bookshelves(BlockState state, Block shelf, Operation<Boolean> op) {
		return op.call(state, shelf) || state.is(BuildingHooks.BOOKSHELVES);
	}
}
