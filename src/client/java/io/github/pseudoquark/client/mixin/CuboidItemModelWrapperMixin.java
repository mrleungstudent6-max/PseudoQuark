package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.client.ItemLooks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CuboidItemModelWrapper.class)
abstract class CuboidItemModelWrapperMixin {
	@ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
	private Collection<BakedQuad> pseudoquark$glint(Collection<BakedQuad> quads, @Local(argsOnly = true) ItemStackRenderState output, @Local(argsOnly = true) ItemStack item) {
		Integer rune = item.hasFoil() ? ItemLooks.rune(item) : null;
		if (rune == null) return quads;
		output.appendModelIdentityElement(rune);
		List<BakedQuad> own = new ArrayList<>(quads);
		ItemLooks.recolour(own, rune);
		return own;
	}
}
