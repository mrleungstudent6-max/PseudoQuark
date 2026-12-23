package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemStackRenderState.LayerRenderState.class)
abstract class LayerRenderStateMixin implements RuneHolder {
	@Unique
	private Integer pseudoquark$rune;

	@Override
	public void pseudoquark$rune(Integer rune) {
		pseudoquark$rune = rune;
	}

	@Inject(method = "clear", at = @At("RETURN"))
	private void pseudoquark$forget(CallbackInfo ci) {
		pseudoquark$rune = null;
	}

	@Inject(method = "render", at = @At("HEAD"))
	private void pseudoquark$begin(CallbackInfo ci) {
		ItemLooks.begin(pseudoquark$rune);
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void pseudoquark$end(CallbackInfo ci) {
		ItemLooks.end();
	}
}
