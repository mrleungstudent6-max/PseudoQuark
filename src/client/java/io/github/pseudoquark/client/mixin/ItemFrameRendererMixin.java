package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.util.*;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("RETURN"))
	private void pseudoquark$dyed(ItemFrame e, ItemFrameRenderState state, float partial, CallbackInfo ci) {
		Integer color = e.getAttached(PqAttachments.FRAME_COLOR);
		if (color == null || state.isInvisible || !Features.on("dyeable_item_frames")) return;
		BlockStateModel model = Minecraft.getInstance().getModelManager().getModel(state.mapId != null ? Renderers.FRAME_MAP : Renderers.FRAME);
		if (model == null) return;
		state.frameModel.clear();
		model.collectParts(RandomSource.create(42), state.frameModel.setupModel(new Matrix4f(), false));
		state.frameModel.tintLayers().add(ARGB.opaque(color));
	}
}
