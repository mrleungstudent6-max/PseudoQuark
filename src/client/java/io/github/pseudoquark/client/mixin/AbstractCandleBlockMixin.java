package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(AbstractCandleBlock.class)
abstract class AbstractCandleBlockMixin {
	@ModifyExpressionValue(method = "addParticlesAndSound", at = @At(value = "FIELD", target = "Lnet/minecraft/core/particles/ParticleTypes;SMALL_FLAME:Lnet/minecraft/core/particles/SimpleParticleType;"))
	private static SimpleParticleType pseudoquark$soul(SimpleParticleType flame, Level level, Vec3 pos, RandomSource random) {
		return Features.on("soul_candles") && level.getBlockState(BlockPos.containing(pos).below()).is(BlockTags.SOUL_FIRE_BASE_BLOCKS) ? ParticleTypes.SOUL_FIRE_FLAME : flame;
	}
}
