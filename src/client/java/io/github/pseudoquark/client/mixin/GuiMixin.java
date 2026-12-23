package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.*;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$camera(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
		if (!CameraMode.active) return;
		CameraMode.draw(g);
		ci.cancel();
	}

	@ModifyExpressionValue(method = "extractCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/equipment/Equippable;cameraOverlay()Ljava/util/Optional;"))
	private Optional<Identifier> pseudoquark$clearView(Optional<Identifier> overlay, @Local ItemStack stack) {
		return Features.on("uses_for_curses") && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP) ? Optional.empty() : overlay;
	}
}
