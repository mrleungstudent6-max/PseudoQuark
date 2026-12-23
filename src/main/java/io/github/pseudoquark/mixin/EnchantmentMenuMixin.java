package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import io.github.pseudoquark.hooks.BuildingHooks;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** This version asks for the one vanilla bookshelf instead of a tag. */
@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
	/** The step that counts the shelves; it has no name of its own. */
	@WrapOperation(method = "method_17411", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
	private boolean pseudoquark$bookshelves(BlockState state, Block shelf, Operation<Boolean> op) {
		return op.call(state, shelf) || state.is(BuildingHooks.BOOKSHELVES);
	}
}
