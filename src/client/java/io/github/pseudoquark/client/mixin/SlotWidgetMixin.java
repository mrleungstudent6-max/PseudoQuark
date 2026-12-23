package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(SlotWidget.class)
abstract class SlotWidgetMixin {
	@Shadow
	@Final
	private Slot slot;

	@Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
	private void pseudoquark$dim(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!slot.isActive() || !ScreenHooks.dimmed(slot)) return;
		AbstractWidget self = (AbstractWidget) (Object) this;
		g.fill(self.getX() + 1, self.getY() + 1, self.getX() + 17, self.getY() + 17, 0xB0202020);
	}
}
