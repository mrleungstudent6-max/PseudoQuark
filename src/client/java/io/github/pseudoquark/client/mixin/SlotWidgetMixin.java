package io.github.pseudoquark.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.client.ScreenHooks;
import io.github.pseudoquark.client.Draw;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class SlotWidgetMixin {
	@Inject(method = "renderSlot", at = @At("RETURN"))
	private void pseudoquark$dim(PoseStack pose, Slot slot, CallbackInfo ci) {
		if (slot.isActive() && ScreenHooks.dimmed(slot)) new Draw(pose).cover(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xB0202020);
	}
}
