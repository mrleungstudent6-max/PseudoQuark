package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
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

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ArmorStand;Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;F)V", at = @At("RETURN"))
	private void pseudoquark$owner(ArmorStand stand, ArmorStandRenderState state, float partial, CallbackInfo ci) {
		boolean statue = Features.on("uses_for_curses") && state.wornHeadProfile != null && EnchantmentHelper.has(stand.getItemBySlot(EquipmentSlot.HEAD), EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
		state.setData(StatueLayer.KEY, statue ? state.wornHeadProfile : null);
		if (statue) {
			state.wornHeadType = null;
			state.showArms = true;
		}
	}

	@Inject(method = "getRenderType(Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$hideStand(ArmorStandRenderState state, boolean visible, boolean transparent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
		if (state.getData(StatueLayer.KEY) != null) cir.setReturnValue(null);
	}
}
