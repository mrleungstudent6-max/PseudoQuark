package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.ConcretePowderBlock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ConcretePowderBlock.class)
abstract class ConcretePowderBlockMixin {
	@ModifyReturnValue(method = {"shouldSolidify", "touchesLiquid"}, at = @At("RETURN"))
	private static boolean pseudoquark$magma(boolean original, BlockGetter level, BlockPos pos) {
		return original && !TweakHooks.onMagma(level, pos);
	}
}
