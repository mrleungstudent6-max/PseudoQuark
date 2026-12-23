package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.inventory.LoomMenu;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LoomMenu.class)
abstract class LoomMenuMixin {
	@ModifyConstant(method = "slotsChanged", constant = @Constant(intValue = 6))
	private int pseudoquark$layers(int six) {
		return TweakHooks.bannerLayers();
	}
}
