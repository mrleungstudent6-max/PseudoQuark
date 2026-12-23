package io.github.pseudoquark.client.mixin;

import io.github.pseudoquark.client.ScreenHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class SlotWidgetMixin {
	@Inject(method = "renderSlot", at = @At("RETURN"))
	private void pseudoquark$dim(GuiGraphics g, Slot slot, CallbackInfo ci) {
		if (slot.isActive() && ScreenHooks.dimmed(slot)) {
			g.flush(); // items wait in a buffer otherwise
			g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, 300, 0xB0202020);
		}
	}
}
