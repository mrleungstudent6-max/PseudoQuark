package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("RETURN"))
	private void pseudoquark$extra(LivingEntity e, LivingEntityRenderState state, float partial, CallbackInfo ci) {
		if (e.getType() == EntityType.COW || e.getType() == EntityType.PIG || e.getType() == EntityType.CHICKEN) Renderers.ANIMAL.set(state, ItemLooks.animalVariant(e.getUUID()));
		else if (e instanceof net.minecraft.world.entity.player.Player) Emotes.KEY.set(state, Emotes.of(e, partial));
	}
}
