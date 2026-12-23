package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.client.ItemLooks;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
	@ModifyExpressionValue(method = {"getFoilBuffer", "getSpecialFoilBuffer"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;glint()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private static RenderType pseudoquark$glint(RenderType original, @Local(argsOnly = true) RenderType base) {
		return ItemLooks.glintOver(base, original, false);
	}

	@ModifyExpressionValue(method = {"getFoilBuffer", "getSpecialFoilBuffer"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;glintTranslucent()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private static RenderType pseudoquark$clearGlint(RenderType original, @Local(argsOnly = true) RenderType base) {
		return ItemLooks.glintOver(base, original, true);
	}

	@ModifyVariable(method = "useTransparentGlint", at = @At("HEAD"), argsOnly = true)
	private static RenderType pseudoquark$plain(RenderType type) {
		return ItemLooks.plain(type);
	}
}
