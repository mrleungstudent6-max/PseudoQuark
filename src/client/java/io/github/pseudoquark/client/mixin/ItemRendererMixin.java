package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void pseudoquark$begin(CallbackInfo ci, @Local(argsOnly = true) ItemStack stack) {
		ItemLooks.begin(stack.hasFoil() ? ItemLooks.rune(stack) : null);
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void pseudoquark$end(CallbackInfo ci) {
		ItemLooks.end();
	}

	@ModifyExpressionValue(method = {"getFoilBuffer", "getCompassFoilBuffer"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;glint()Lnet/minecraft/client/renderer/RenderType;"))
	private static RenderType pseudoquark$glint(RenderType original) {
		return ItemLooks.itemGlint(original);
	}

	@ModifyExpressionValue(method = "getFoilBuffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;glintTranslucent()Lnet/minecraft/client/renderer/RenderType;"))
	private static RenderType pseudoquark$clearGlint(RenderType original) {
		return ItemLooks.clearGlint(original);
	}

	@ModifyExpressionValue(method = {"getFoilBufferDirect", "getCompassFoilBufferDirect"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;glintDirect()Lnet/minecraft/client/renderer/RenderType;"))
	private static RenderType pseudoquark$directGlint(RenderType original) {
		return ItemLooks.itemGlint(original);
	}

	@ModifyExpressionValue(method = "getArmorFoilBuffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;armorEntityGlint()Lnet/minecraft/client/renderer/RenderType;"))
	private static RenderType pseudoquark$armorGlint(RenderType original) {
		return ItemLooks.armorGlint(original);
	}
}
