package io.github.pseudoquark.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.block.SimpleBlocks.CrystalLamp;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import io.github.pseudoquark.item.ItemData;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vanilla asks for a dye only. */
@Mixin(BeaconBlockEntity.class)
abstract class BeaconColourMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeColor;getTextureDiffuseColors()[F"))
	private static float[] pseudoquark$lampColour(DyeColor c, Operation<float[]> op, @Local Block b) {
		return b instanceof CrystalLamp l ? ItemData.floats(l.rgb) : op.call(c);
	}
}
