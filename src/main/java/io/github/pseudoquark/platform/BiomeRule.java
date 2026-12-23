package io.github.pseudoquark.platform;

import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Adds one placed feature to every biome that matches; asked again each time a world loads. */
public record BiomeRule(ResourceKey<PlacedFeature> placed, Decoration step, Predicate<Holder<Biome>> where) {}
