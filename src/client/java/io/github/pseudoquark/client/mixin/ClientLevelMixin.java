package io.github.pseudoquark.client.mixin;

import net.minecraft.util.Mth;
import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@ModifyReturnValue(method = "calculateBlockTint", at = @At("RETURN"))
	private int pseudoquark$greener(int color, BlockPos pos, ColorResolver resolver) {
		if (resolver != BiomeColors.GRASS_COLOR_RESOLVER || !Features.on("greener_grass")) return color;
		int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
		if (Features.opt("greener_grass", "alpha_style") != 0) {
			r = (r + 0x7C * 3) / 4;
			g = (g + 0xE8 * 3) / 4;
			b = (b + 0x4A * 3) / 4;
		}
		r = Mth.clamp(r + Features.opt("greener_grass", "red"), 0, 255);
		g = Mth.clamp(g + Features.opt("greener_grass", "green"), 0, 255);
		b = Mth.clamp(b + Features.opt("greener_grass", "blue"), 0, 255);
		return color & 0xFF000000 | r << 16 | g << 8 | b;
	}
}
