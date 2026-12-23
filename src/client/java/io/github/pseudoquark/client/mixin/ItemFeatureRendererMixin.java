package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.client.ItemLooks;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFeatureRenderer.class)
abstract class ItemFeatureRendererMixin {
	@ModifyReturnValue(method = "getFoilRenderType", at = @At("RETURN"))
	private static RenderType pseudoquark$glint(RenderType original, RenderType base, boolean sheeted) {
		RenderType own = ItemLooks.glintOver(base, original == RenderTypes.glintTranslucent());
		return own == null ? original : own;
	}
}
