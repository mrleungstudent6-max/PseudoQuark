package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(CuboidItemModelWrapper.class)
abstract class CuboidItemModelWrapperMixin {
	@ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setQuads(Lnet/minecraft/client/resources/model/geometry/ItemQuads;)V"))
	private ItemQuads pseudoquark$glint(ItemQuads quads, @Local(argsOnly = true) ItemStackRenderState output, @Local(argsOnly = true) ItemStack item) {
		Integer rune = item.hasFoil() ? ItemLooks.rune(item) : null;
		if (rune == null) return quads;
		output.appendModelIdentityElement(rune);
		return ItemLooks.recolour(quads, rune);
	}
}
