package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.Optional;
import net.minecraft.client.gui.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$camera(GuiGraphics g, float t, CallbackInfo ci) {
		if (!CameraMode.active) return;
		CameraMode.draw(g);
		ci.cancel();
	}

	@Inject(method = "renderHotbar", at = @At("RETURN"))
	private void pseudoquark$aroundHotbar(float t, GuiGraphics g, CallbackInfo ci) {
		PqHud.ticker(g);
		PqHud.hotbarRows(g);
		PqHud.elytra(g);
	}

	@Inject(method = "renderCrosshair", at = @At("RETURN"))
	private void pseudoquark$aroundCrosshair(GuiGraphics g, CallbackInfo ci) {
		PqHud.aroundCrosshair(g);
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
	private boolean pseudoquark$clearView(boolean pumpkin, @Local ItemStack stack) {
		return pumpkin && !(Features.on("uses_for_curses") && EnchantmentHelper.hasVanishingCurse(stack));
	}
}
