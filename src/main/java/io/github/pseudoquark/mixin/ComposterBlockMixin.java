package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import io.github.pseudoquark.hooks.TweakHooks;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import net.minecraft.world.level.block.ComposterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge has its own table, see ComposterValueMixin there. */
@Mixin(ComposterBlock.class)
abstract class ComposterBlockMixin {
	@WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Object2FloatMap;containsKey(Ljava/lang/Object;)Z", remap = false), require = 0)
	private boolean pseudoquark$scraps(Object2FloatMap<?> map, Object item, Operation<Boolean> op) {
		return op.call(map, item) || TweakHooks.composts(item);
	}

	@WrapOperation(method = "insertItem", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Object2FloatMap;containsKey(Ljava/lang/Object;)Z", remap = false), require = 0)
	private static boolean pseudoquark$villagerScraps(Object2FloatMap<?> map, Object item, Operation<Boolean> op) {
		return op.call(map, item) || TweakHooks.composts(item);
	}

	@WrapOperation(method = "addItem", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Object2FloatMap;getFloat(Ljava/lang/Object;)F", remap = false), require = 0)
	private static float pseudoquark$chance(Object2FloatMap<?> map, Object item, Operation<Float> op) {
		return TweakHooks.composts(item) ? Math.max(TweakHooks.COMPOST_CHANCE, op.call(map, item)) : op.call(map, item);
	}
}
