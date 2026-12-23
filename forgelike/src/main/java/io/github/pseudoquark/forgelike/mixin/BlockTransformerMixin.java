package io.github.pseudoquark.forgelike.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.platform.Stripping;
import net.minecraft.core.Holder;
import net.minecraft.core.component.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockTransformer.class)
abstract class BlockTransformerMixin {
	@ModifyReturnValue(method = "transformBlock", at = @At("RETURN"))
	private InteractionResult pseudoquark$strip(InteractionResult r, @Local(argsOnly = true) UseOnContext context) {
		if (r != InteractionResult.PASS || (Object) this == Stripping.EXTRA) return r;
		Holder<BlockTransformer> h = context.getItemInHand().get(DataComponents.BLOCK_TRANSFORMER);
		return h != null && h.is(BlockTransformers.AXE) ? Stripping.strip(context) : r;
	}
}
