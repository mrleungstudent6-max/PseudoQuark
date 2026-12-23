package io.github.pseudoquark.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.block.SimpleBlocks.CrystalLamp;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge and NeoForge let the block itself answer, see Loader.lamp. */
@Mixin(BeaconBlockEntity.class)
abstract class BeaconColourMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeColor;getTextureDiffuseColor()I"))
	private static int pseudoquark$lampColour(DyeColor c, Operation<Integer> op, @Local BeaconBeamBlock b) {
		return b instanceof CrystalLamp l ? l.rgb : op.call(c);
	}
}
