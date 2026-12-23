package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BannerPatternLayers.class)
abstract class BannerPatternLayersMixin {
	@ModifyConstant(method = "addToTooltip", constant = @Constant(intValue = 6))
	private int pseudoquark$layers(int six) {
		return TweakHooks.bannerLayers();
	}
}
