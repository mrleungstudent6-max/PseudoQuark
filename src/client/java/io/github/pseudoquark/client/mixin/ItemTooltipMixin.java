package io.github.pseudoquark.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.client.Tooltips;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells whose tooltip is drawn, for the picture in it. */
@Mixin({Screen.class, CreativeModeInventoryScreen.class})
abstract class ItemTooltipMixin {
	@Inject(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
	private void pseudoquark$begin(PoseStack pose, ItemStack stack, int x, int y, CallbackInfo ci) {
		Tooltips.begin(stack);
	}

	@Inject(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("RETURN"))
	private void pseudoquark$end(PoseStack pose, ItemStack stack, int x, int y, CallbackInfo ci) {
		Tooltips.end();
	}
}
