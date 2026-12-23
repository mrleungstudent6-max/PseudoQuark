package io.github.pseudoquark.world;

import com.mojang.serialization.MapCodec;
import io.github.pseudoquark.*;
import java.util.*;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.phys.Vec3;

/** Hooks generators into biomes. The selectors run when a world loads, so switches take effect with the next world load. */
public final class WorldHooks {
	public static final ResourceKey<Biome> WEALD = ResourceKey.create(Registries.BIOME, PseudoQuark.id("glimmering_weald"));

	/** Trunk of azalea trees: our wood when enabled, vanilla oak otherwise. */
	public enum AzaleaLog implements BlockStateProvider {
		INSTANCE;

		public static final MapCodec<AzaleaLog> CODEC = MapCodec.unit(INSTANCE);

		@Override
		public MapCodec<AzaleaLog> codec() {
			return CODEC;
		}

		@Override
		public BlockState getState(LevelAccessor level, RandomSource random, BlockPos pos) {
			return (Features.on("azalea_wood") ? Content.block("azalea_log") : Blocks.OAK_LOG).defaultBlockState();
		}
	}

	private WorldHooks() {}

	@SafeVarargs
	private static Predicate<BiomeSelectionContext> in(ResourceKey<Biome>... biomes) {
		return BiomeSelectors.includeByKey(biomes);
	}

	private static Predicate<BiomeSelectionContext> tag(TagKey<Biome> t) {
		return BiomeSelectors.tag(t);
	}

	private static void add(String feature, String placed, Decoration step, Predicate<BiomeSelectionContext> where) {
		BiomeModifications.create(PseudoQuark.id(placed)).add(ModificationPhase.ADDITIONS, where.and(c -> Features.on(feature)),
			c -> c.getGenerationSettings().addFeature(step, ResourceKey.create(Registries.PLACED_FEATURE, PseudoQuark.id(placed))));
	}

	private static void biomes() {
		Predicate<BiomeSelectionContext> overworld = BiomeSelectors.foundInOverworld().or(in(WEALD)), ocean = tag(BiomeTags.IS_OCEAN), cold = c -> c.getBiome().getBaseTemperature() < 0.15F;
		Predicate<BiomeSelectionContext> forest = tag(BiomeTags.IS_FOREST);
		add("stone_clusters", "cluster_limestone", Decoration.UNDERGROUND_ORES, ocean.or(in(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)));
		add("stone_clusters", "cluster_jasper", Decoration.UNDERGROUND_ORES, tag(BiomeTags.IS_BADLANDS).or(in(Biomes.DESERT)));
		add("stone_clusters", "cluster_shale", Decoration.UNDERGROUND_ORES, overworld.and(cold).and(ocean.negate()));
		add("stone_clusters", "cluster_calcite", Decoration.UNDERGROUND_ORES, tag(BiomeTags.IS_MOUNTAIN));
		add("stone_clusters", "cluster_myalite", Decoration.UNDERGROUND_ORES, in(Biomes.END_HIGHLANDS));
		add("permafrost", "permafrost_peaks", Decoration.UNDERGROUND_ORES, in(Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS));
		add("permafrost", "permafrost_sea", Decoration.UNDERGROUND_ORES, in(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN));
		add("corundum", "corundum_growth", Decoration.UNDERGROUND_DECORATION, overworld.and(ocean.negate()));
		add("monster_boxes", "monster_box", Decoration.UNDERGROUND_DECORATION, overworld.and(in(Biomes.DEEP_DARK).negate()));
		add("nether_obsidian_spikes", "obsidian_spike", Decoration.SURFACE_STRUCTURES, BiomeSelectors.foundInTheNether());
		add("spiral_spires", "spiral_spire", Decoration.SURFACE_STRUCTURES, in(Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS));
		add("fairy_rings", "fairy_ring_forest", Decoration.TOP_LAYER_MODIFICATION, forest);
		add("fairy_rings", "fairy_ring_plains", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS));
		add("fallen_logs", "fallen_oak", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.FOREST, Biomes.FLOWER_FOREST));
		add("fallen_logs", "fallen_birch", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST));
		add("fallen_logs", "fallen_spruce", Decoration.TOP_LAYER_MODIFICATION, tag(BiomeTags.IS_TAIGA));
		add("fallen_logs", "fallen_jungle", Decoration.TOP_LAYER_MODIFICATION, tag(BiomeTags.IS_JUNGLE));
		add("fallen_logs", "fallen_dark_oak", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.DARK_FOREST));
		add("fallen_logs", "fallen_acacia", Decoration.TOP_LAYER_MODIFICATION, tag(BiomeTags.IS_SAVANNA));
		add("fallen_logs", "fallen_cherry", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.CHERRY_GROVE));
		add("cherry_grove_water_petals", "water_petals", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.CHERRY_GROVE, Biomes.RIVER));
		add("chorus_vegetation", "chorus_vegetation", Decoration.VEGETAL_DECORATION, in(Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS));
		add("trumpet_wood", "frost_trumpet_trees", Decoration.VEGETAL_DECORATION, in(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.TAIGA));
		add("trumpet_wood", "marsh_trumpet_trees", Decoration.VEGETAL_DECORATION, in(Biomes.SWAMP, Biomes.MANGROVE_SWAMP));
		add("trumpet_wood", "ember_trumpet_trees", Decoration.VEGETAL_DECORATION, tag(BiomeTags.IS_SAVANNA));
		add("trumpet_wood", "sun_trumpet_trees", Decoration.VEGETAL_DECORATION, in(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS));
		add("trumpet_wood", "mesa_trumpet_trees", Decoration.VEGETAL_DECORATION, tag(BiomeTags.IS_BADLANDS));
	}

	// ------------------------------------------------------------ viaducts

	/** Follows connected crystals from `start`; null when there is no usable way out. */
	public static Vec3 follow(Level l, BlockPos start, RandomSource r) {
		if (!Features.on("myalite_viaducts")) return null;
		Block crystal = Content.block("myalite_crystal");
		Set<BlockPos> seen = new HashSet<>();
		BlockPos at = start;
		Direction last = null;
		while (true) {
			if (!seen.add(at) || seen.size() > Features.opt("myalite_viaducts", "max_length")) return null;
			List<Direction> next = new ArrayList<>();
			for (Direction d : Direction.values()) if ((last == null || d != last.getOpposite()) && l.isLoaded(at.relative(d)) && l.getBlockState(at.relative(d)).is(crystal)) next.add(d);
			if (next.isEmpty()) break;
			last = next.get(r.nextInt(next.size()));
			at = at.relative(last);
		}
		if (last == null) return null;
		List<Direction> tries = new ArrayList<>(List.of(last));
		for (Direction d : Direction.values()) if (d != last && d != last.getOpposite()) tries.add(d);
		for (Direction d : tries) {
			BlockPos p = d == Direction.DOWN ? at.below(2) : at.relative(d);
			if (free(l, p) && free(l, p.above())) return Vec3.atBottomCenterOf(p);
		}
		return null;
	}

	private static boolean free(Level l, BlockPos p) {
		return l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getFluidState(p).isEmpty();
	}

	public static void init() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, PseudoQuark.id("special"), SpecialFeature.CODEC);
		Registry.register(BuiltInRegistries.BLOCK_STATE_PROVIDER_TYPE, PseudoQuark.id("azalea_log"), AzaleaLog.CODEC);
		biomes();
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
			if (e.level() instanceof ServerLevel l && e.getAttachedOrElse(PqAttachments.FROM_MONSTER_BOX, false) && Features.on("monster_boxes"))
				e.dropFromLootTable(l, source, source.getEntity() instanceof Player, ResourceKey.create(Registries.LOOT_TABLE, PseudoQuark.id("gameplay/monster_box")));
		});
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (key.identifier().equals(Identifier.withDefaultNamespace("gameplay/sniffer_digging")) && Features.on("ashen_wood")) builder.modifyPools(p -> p.add(LootItem.lootTableItem(Content.item("ashen_sapling"))));
		});
	}
}
