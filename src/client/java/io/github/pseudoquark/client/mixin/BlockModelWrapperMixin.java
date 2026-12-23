package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.item.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BlockModelWrapper.class)
abstract class BlockModelWrapperMixin {
	/** NeoForge makes the layers in a lambda, so go through all of them; they belong to the same item. */
	@Inject(method = "update", at = @At("RETURN"))
	private void pseudoquark$glint(CallbackInfo ci, @Local(argsOnly = true) ItemStackRenderState state, @Local(argsOnly = true) ItemStack item) {
		var rune = item.hasFoil() ? ItemLooks.rune(item) : null;
		for (int i = 0; i < state.activeLayerCount; i++) ((RuneHolder) state.layers[i]).pseudoquark$rune(rune);
	}
}
