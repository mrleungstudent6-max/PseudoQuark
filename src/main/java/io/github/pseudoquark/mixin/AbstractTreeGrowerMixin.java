package io.github.pseudoquark.mixin;

import java.util.Random;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Azaleas grow the tree of the data packs, where its trunk is replaced, and not the one built into the game. */
@Mixin(AbstractTreeGrower.class)
abstract class AbstractTreeGrowerMixin {
	@ModifyExpressionValue(method = "growTree", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/grower/AbstractTreeGrower;getConfiguredFeature(Ljava/util/Random;Z)Lnet/minecraft/core/Holder;"))
	private Holder<? extends ConfiguredFeature<?, ?>> pseudoquark$azalea(Holder<? extends ConfiguredFeature<?, ?>> original, @Local(argsOnly = true) ServerLevel level) {
		if (original != TreeFeatures.AZALEA_TREE) return original;
		return level.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).getHolder(ResourceKey.create(Registry.CONFIGURED_FEATURE_REGISTRY, TreeFeatures.AZALEA_TREE.unwrapKey().orElseThrow().location())).<Holder<? extends ConfiguredFeature<?, ?>>>map(h -> h).orElse(original);
	}
}
