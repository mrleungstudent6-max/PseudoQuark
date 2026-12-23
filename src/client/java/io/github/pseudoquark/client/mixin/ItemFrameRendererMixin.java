package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("RETURN"))
	private void pseudoquark$dyed(ItemFrame e, ItemFrameRenderState state, float partial, CallbackInfo ci) {
		Renderers.DYE.set(state, Features.on("dyeable_item_frames") ? PqAttachments.FRAME_COLOR.get(e) : null);
	}

	/** A dyed frame uses a grey model and gets its colour here. */
	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitBlockModel(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/block/model/BlockStateModel;FFFIII)V"))
	private void pseudoquark$tint(SubmitNodeCollector out, PoseStack pose, RenderType type, BlockStateModel vanilla, float r, float g, float b, int light, int overlay, int outline, Operation<Void> op, @Local(argsOnly = true) ItemFrameRenderState state) {
		Integer color = Renderers.DYE.get(state);
		BlockStateModel model = color == null ? null : ClientPlatform.model(state.mapId != null ? Renderers.FRAME_MAP : Renderers.FRAME);
		if (model == null) op.call(out, pose, type, vanilla, r, g, b, light, overlay, outline);
		else op.call(out, pose, type, model, (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, light, overlay, outline);
	}
}
