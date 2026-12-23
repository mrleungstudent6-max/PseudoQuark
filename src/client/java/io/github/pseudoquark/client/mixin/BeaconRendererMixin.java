package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.hooks.ToolHooks;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BeaconRenderer.class)
abstract class BeaconRendererMixin {
	@Inject(method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("RETURN"))
	private void pseudoquark$bent(BeaconBlockEntity be, float partial, PoseStack pose, MultiBufferSource out, int light, int overlay, CallbackInfo ci) {
		List<ToolHooks.Beam> beams = ((ToolHooks.RedirectedBeacon) be).pseudoquark$beams();
		if (beams == null) return;
		for (ToolHooks.Beam b : beams) {
			pose.pushPose();
			pose.translate(b.from().getX() - be.getBlockPos().getX() + 0.5, b.from().getY() - be.getBlockPos().getY() + 0.5, b.from().getZ() - be.getBlockPos().getZ() + 0.5);
			pose.mulPose(b.dir().getRotation());
			pose.translate(-0.5, 0, -0.5);
			BeaconRenderer.renderBeaconBeam(pose, out, BeaconRenderer.BEAM_LOCATION, partial, 1, be.getLevel().getGameTime(), 0, b.length(), io.github.pseudoquark.item.ItemData.floats(b.color()), 0.2F * b.strength(), 0.25F * b.strength());
			pose.popPose();
		}
	}
}
