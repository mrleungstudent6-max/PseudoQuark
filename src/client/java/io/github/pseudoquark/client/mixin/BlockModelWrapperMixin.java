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
	@Inject(method = "update", at = @At("RETURN"))
	private void pseudoquark$glint(CallbackInfo ci, @Local(argsOnly = true) ItemStack item, @Local ItemStackRenderState.LayerRenderState layer) {
		((RuneHolder) layer).pseudoquark$rune(item.hasFoil() ? ItemLooks.rune(item) : null);
	}
}
