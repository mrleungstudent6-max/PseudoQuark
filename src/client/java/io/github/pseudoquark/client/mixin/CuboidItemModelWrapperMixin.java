package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.*;
import java.util.*;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(CuboidItemModelWrapper.class)
abstract class CuboidItemModelWrapperMixin {
	@ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
	private Collection<BakedQuad> pseudoquark$glint(Collection<BakedQuad> quads, @Local(argsOnly = true) ItemStackRenderState output, @Local(argsOnly = true) ItemStack item) {
		Integer rune = item.hasFoil() ? ItemLooks.rune(item) : null;
		if (rune == null) return quads;
		output.appendModelIdentityElement(rune);
		return ItemLooks.recolour((List<BakedQuad>) quads, rune);
	}
}
