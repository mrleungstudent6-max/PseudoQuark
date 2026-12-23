package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.client.ItemLooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The needle of the compass is worked out in a nameless class in this version. */
@Mixin(targets = "net.minecraft.client.renderer.item.ItemProperties$2")
abstract class CompassAngleMixin {
	@ModifyExpressionValue(method = "unclampedCall", at = {
		@At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemProperties$2;getSpawnPosition(Lnet/minecraft/client/multiplayer/ClientLevel;)Lnet/minecraft/core/BlockPos;"),
		@At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemProperties$2;getLodestonePosition(Lnet/minecraft/world/level/Level;Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/core/BlockPos;")
	})
	private BlockPos pseudoquark$target(BlockPos vanilla, @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) ClientLevel level) {
		return ItemLooks.compassTarget(stack, level, vanilla);
	}
}
