package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.client.ItemLooks;
import net.minecraft.client.renderer.item.BlockModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BlockModelWrapper.class)
abstract class BlockModelWrapperMixin {
	@ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setRenderType(Lnet/minecraft/client/renderer/rendertype/RenderType;)V"))
	private RenderType pseudoquark$glint(RenderType type, @Local(argsOnly = true) ItemStackRenderState output, @Local(argsOnly = true) ItemStack item) {
		Integer rune = item.hasFoil() ? ItemLooks.rune(item) : null;
		if (rune == null) return type;
		output.appendModelIdentityElement(rune);
		return ItemLooks.recolour(type, rune);
	}
}
