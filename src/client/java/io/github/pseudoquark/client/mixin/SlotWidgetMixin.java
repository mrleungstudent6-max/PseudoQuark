package io.github.pseudoquark.client.mixin;

import io.github.pseudoquark.client.ScreenHooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class SlotWidgetMixin {
	@Inject(method = "extractSlot", at = @At("RETURN"))
	private void pseudoquark$dim(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		if (slot.isActive() && ScreenHooks.dimmed(slot)) g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xB0202020);
	}
}
