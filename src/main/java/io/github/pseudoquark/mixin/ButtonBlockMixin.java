package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.block.SimpleBlocks;
import net.minecraft.world.level.block.ButtonBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ButtonBlock.class)
abstract class ButtonBlockMixin {
	@ModifyReturnValue(method = "getPressDuration", at = @At("RETURN"))
	private int pseudoquark$ticks(int vanilla) {
		return (Object) this instanceof SimpleBlocks.TimedButton b ? b.ticks : vanilla;
	}
}
