package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.pseudoquark.client.CameraMode;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The camera's filter takes the place of whatever effect looking through a mob's eyes has. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@ModifyExpressionValue(method = "render", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/renderer/GameRenderer;postEffectId:Lnet/minecraft/resources/ResourceLocation;"))
	private ResourceLocation pseudoquark$filter(ResourceLocation original) {
		ResourceLocation e = CameraMode.effect();
		return e == null ? original : e;
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/renderer/GameRenderer;effectActive:Z"))
	private boolean pseudoquark$filterActive(boolean original) {
		return original || CameraMode.effect() != null;
	}
}
