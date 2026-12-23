package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.hooks.ToolHooks;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BeaconRenderer.class)
abstract class BeaconRendererMixin {
	@Inject(method = "extract", at = @At("RETURN"))
	private static void pseudoquark$beams(BlockEntity be, BeaconRenderState state, float partial, Vec3 camera, CallbackInfo ci) {
		state.setData(Renderers.BEAMS, be instanceof ToolHooks.RedirectedBeacon r ? r.pseudoquark$beams() : null);
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/BeaconRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("RETURN"))
	private void pseudoquark$bent(BeaconRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera, CallbackInfo ci) {
		List<ToolHooks.Beam> beams = state.getData(Renderers.BEAMS);
		if (beams == null) return;
		for (ToolHooks.Beam b : beams) {
			pose.pushPose();
			pose.translate(b.from().getX() - state.blockPos.getX() + 0.5, b.from().getY() - state.blockPos.getY() + 0.5, b.from().getZ() - state.blockPos.getZ() + 0.5);
			pose.rotate(b.dir().getRotation());
			pose.translate(-0.5, 0, -0.5);
			BeaconRenderer.submitBeaconBeam(pose, out, BeaconRenderer.BEAM_LOCATION, 1, state.animationTime, 0, b.length(), b.color(), 0.2F * b.strength(), 0.25F * b.strength());
			pose.popPose();
		}
	}
}
