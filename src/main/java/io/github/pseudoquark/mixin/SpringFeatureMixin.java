package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(SpringFeature.class)
abstract class SpringFeatureMixin {
	/** A lava spring without any opening is one of the hidden pockets in netherrack. */
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$noPocket(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> cir) {
		SpringFeature self = (SpringFeature) (Object) this;
		if (self.holeCount() == 0 && self.state().is(FluidTags.LAVA) && self.validBlocks().contains(Blocks.NETHERRACK.builtInRegistryHolder()) && Features.on("no_more_lava_pockets")) cir.setReturnValue(false);
	}
}
