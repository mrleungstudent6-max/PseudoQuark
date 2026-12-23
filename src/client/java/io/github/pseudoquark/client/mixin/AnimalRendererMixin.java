package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin({CowRenderer.class, PigRenderer.class, ChickenRenderer.class})
abstract class AnimalRendererMixin {
	@ModifyReturnValue(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Lnet/minecraft/resources/ResourceLocation;", at = @At("RETURN"))
	private ResourceLocation pseudoquark$variant(ResourceLocation texture, LivingEntityRenderState state) {
		return ItemLooks.animalTexture(texture, java.util.Objects.requireNonNullElse(Renderers.ANIMAL.get(state), 0));
	}
}
