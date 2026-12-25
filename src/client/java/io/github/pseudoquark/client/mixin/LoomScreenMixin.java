package io.github.pseudoquark.client.mixin;

import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** The screen counts the layers itself and hides the patterns when it thinks the banner is full. */
@Mixin(LoomScreen.class)
abstract class LoomScreenMixin {
	@ModifyConstant(method = "containerChanged", constant = @Constant(intValue = 6))
	private int pseudoquark$layers(int six) {
		return TweakHooks.bannerLayers();
	}
}
