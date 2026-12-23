package io.github.pseudoquark.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import io.github.pseudoquark.item.PqItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bars are reserved for wear in this version. */
@Mixin(ItemRenderer.class)
abstract class ItemBarMixin {
	@Shadow
	protected abstract void fillRect(BufferBuilder out, int x, int y, int w, int h, int r, int g, int b, int a);

	@Inject(method = "renderGuiItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("RETURN"))
	private void pseudoquark$bar(Font font, ItemStack stack, int x, int y, @Nullable String text, CallbackInfo ci) {
		if (!(stack.getItem() instanceof PqItems.Barred)) return;
		PqItems.Barred bar = (PqItems.Barred) stack.getItem();
		if (!bar.isBarVisible(stack)) return;
		int c = bar.getBarColor(stack);
		RenderSystem.disableDepthTest();
		RenderSystem.disableTexture();
		RenderSystem.disableAlphaTest();
		RenderSystem.disableBlend();
		BufferBuilder out = Tesselator.getInstance().getBuilder();
		fillRect(out, x + 2, y + 13, 13, 2, 0, 0, 0, 255);
		fillRect(out, x + 2, y + 13, bar.getBarWidth(stack), 1, c >> 16 & 255, c >> 8 & 255, c & 255, 255);
		RenderSystem.enableBlend();
		RenderSystem.enableAlphaTest();
		RenderSystem.enableTexture();
		RenderSystem.enableDepthTest();
	}
}
