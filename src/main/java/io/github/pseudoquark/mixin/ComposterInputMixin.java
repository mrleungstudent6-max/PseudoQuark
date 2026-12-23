package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import io.github.pseudoquark.hooks.TweakHooks;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import net.minecraft.world.level.block.ComposterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge has its own table, see ComposterValueMixin there. */
@Mixin(targets = "net.minecraft.world.level.block.ComposterBlock$InputContainer")
abstract class ComposterInputMixin {
	@WrapOperation(method = "canPlaceItemThroughFace", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Object2FloatMap;containsKey(Ljava/lang/Object;)Z", remap = false), require = 0)
	private boolean pseudoquark$scraps(Object2FloatMap<?> map, Object item, Operation<Boolean> op) {
		return op.call(map, item) || TweakHooks.composts(item);
	}
}
