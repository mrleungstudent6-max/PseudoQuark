package io.github.pseudoquark.platform;

import java.util.function.Predicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** Adds one placed feature to every biome that matches; asked again each time a world loads. */
public record BiomeRule(ResourceKey<ConfiguredFeature<?, ?>> placed, Decoration step, Predicate<Place> where) {
	/** A biome together with its name, which it does not know itself. */
	public record Place(ResourceKey<Biome> key, Biome biome) {}
}
