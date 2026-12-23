package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.*;
import io.github.pseudoquark.client.ItemLooks;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFeatureRenderer.class)
abstract class ItemFeatureRendererMixin {
	@Unique
	private Identifier pseudoquark$sheen;

	@WrapOperation(method = "prepareFoilSubmit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer;getFoilBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
	private VertexConsumer pseudoquark$which(ItemFeatureRenderer self, RenderType type, PoseStack.Pose pose, Operation<VertexConsumer> op, @Local BakedQuad quad) {
		pseudoquark$sheen = ItemLooks.sheen(quad);
		try {
			return op.call(self, type, pose);
		} finally {
			pseudoquark$sheen = null;
		}
	}

	@ModifyExpressionValue(method = "getFoilBuffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;glint()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType pseudoquark$glint(RenderType type) {
		return pseudoquark$sheen == null ? type : ItemLooks.glintType(pseudoquark$sheen, false);
	}

	@ModifyExpressionValue(method = "getFoilBuffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;glintTranslucent()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType pseudoquark$glintTranslucent(RenderType type) {
		return pseudoquark$sheen == null ? type : ItemLooks.glintType(pseudoquark$sheen, true);
	}
}
