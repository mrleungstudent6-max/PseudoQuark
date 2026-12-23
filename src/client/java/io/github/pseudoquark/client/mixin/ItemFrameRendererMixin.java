package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
	@Unique
	private static Integer pseudoquark$dye(ItemFrame e) {
		return Features.on("dyeable_item_frames") ? PqAttachments.FRAME_COLOR.get(e) : null;
	}

	/** A dyed frame uses a grey model and gets its colour from the three factors below. */
	@ModifyExpressionValue(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/ModelManager;getModel(Lnet/minecraft/client/resources/model/ModelResourceLocation;)Lnet/minecraft/client/resources/model/BakedModel;"))
	private BakedModel pseudoquark$grey(BakedModel vanilla, @Local(argsOnly = true) ItemFrame e) {
		BakedModel model = pseudoquark$dye(e) == null ? null : ClientPlatform.model(e.getItem().getItem() == Items.FILLED_MAP ? Renderers.FRAME_MAP : Renderers.FRAME);
		return model == null ? vanilla : model;
	}

	@Unique
	private static float pseudoquark$part(float white, ItemFrame e, int shift) {
		Integer color = pseudoquark$dye(e);
		return color == null ? white : (color >> shift & 255) / 255F;
	}

	@ModifyConstant(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", constant = @Constant(floatValue = 1, ordinal = 0))
	private float pseudoquark$red(float white, @Local(argsOnly = true) ItemFrame e) {
		return pseudoquark$part(white, e, 16);
	}

	@ModifyConstant(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", constant = @Constant(floatValue = 1, ordinal = 1))
	private float pseudoquark$green(float white, @Local(argsOnly = true) ItemFrame e) {
		return pseudoquark$part(white, e, 8);
	}

	@ModifyConstant(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", constant = @Constant(floatValue = 1, ordinal = 2))
	private float pseudoquark$blue(float white, @Local(argsOnly = true) ItemFrame e) {
		return pseudoquark$part(white, e, 0);
	}
}
