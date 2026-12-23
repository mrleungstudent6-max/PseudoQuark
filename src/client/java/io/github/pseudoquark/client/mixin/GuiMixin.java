package io.github.pseudoquark.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.Optional;
import net.minecraft.client.gui.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$camera(PoseStack pose, float t, CallbackInfo ci) {
		if (!CameraMode.active) return;
		CameraMode.draw(new Draw(pose));
		ci.cancel();
	}

	@Inject(method = "renderHotbar", at = @At("RETURN"))
	private void pseudoquark$aroundHotbar(float t, PoseStack pose, CallbackInfo ci) {
		Draw g = new Draw(pose);
		PqHud.ticker(g);
		PqHud.hotbarRows(g);
		PqHud.elytra(g);
	}

	@Inject(method = "renderCrosshair", at = @At("RETURN"))
	private void pseudoquark$aroundCrosshair(PoseStack pose, CallbackInfo ci) {
		PqHud.aroundCrosshair(new Draw(pose));
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
	private Item pseudoquark$clearView(Item worn, @Local ItemStack stack) {
		return Features.on("uses_for_curses") && EnchantmentHelper.hasVanishingCurse(stack) ? Items.AIR : worn;
	}
}
