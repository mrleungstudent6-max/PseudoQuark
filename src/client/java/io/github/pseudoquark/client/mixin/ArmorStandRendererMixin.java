package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ArmorStandRenderer.class)
abstract class ArmorStandRendererMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void pseudoquark$statue(EntityRendererProvider.Context c, CallbackInfo ci) {
		((LayerAccess) this).pseudoquark$add(new StatueLayer((ArmorStandRenderer) (Object) this, c));
	}

	@Inject(method = "getRenderType(Lnet/minecraft/world/entity/decoration/ArmorStand;ZZZ)Lnet/minecraft/client/renderer/RenderType;", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$hideStand(ArmorStand stand, boolean visible, boolean transparent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
		if (StatueLayer.of(stand) != null) cir.setReturnValue(null);
	}
}
