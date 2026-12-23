package io.github.pseudoquark.world;

import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import io.github.pseudoquark.platform.*;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import com.mojang.serialization.Codec;
import io.github.pseudoquark.*;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.feature.stateproviders.*;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.phys.Vec3;

/** Hooks generators into biomes. The selectors run when a world loads, so switches take effect with the next world load. */
public final class WorldHooks {
	public static final ResourceKey<Biome> WEALD = ResourceKey.create(Registry.BIOME_REGISTRY, PseudoQuark.id("glimmering_weald"));

	public static final List<BiomeRule> RULES = new ArrayList<>();

	/** Trunk of azalea trees: our wood when enabled, vanilla oak otherwise. */
	public static final class AzaleaLog extends BlockStateProvider {
		public static final AzaleaLog INSTANCE = new AzaleaLog();
		public static final BlockStateProviderType<AzaleaLog> TYPE = new BlockStateProviderType<>(Codec.unit(INSTANCE));

		@Override
		protected BlockStateProviderType<AzaleaLog> type() {
			return TYPE;
		}

		@Override
		public BlockState getState(Random random, BlockPos pos) {
			return (Features.on("azalea_wood") ? Content.block("azalea_log") : Blocks.OAK_LOG).defaultBlockState();
		}
	}

	private WorldHooks() {}

	@SafeVarargs
	private static Predicate<Holder<Biome>> in(ResourceKey<Biome>... biomes) {
		return b -> Arrays.stream(biomes).anyMatch(b::is);
	}

	private static Predicate<Holder<Biome>> tag(TagKey<Biome> t) {
		return b -> b.is(t);
	}

	/** Tells apart what this version has no tags for. */
	private static boolean category(Holder<Biome> b, Biome.BiomeCategory c) {
		return Biome.getBiomeCategory(b) == c;
	}

	private static void add(String feature, String placed, Decoration step, Predicate<Holder<Biome>> where) {
		RULES.add(new BiomeRule(ResourceKey.create(Registry.PLACED_FEATURE_REGISTRY, PseudoQuark.id(placed)), step, where.and(b -> Features.on(feature))));
	}

	private static void biomes() {
		Predicate<Holder<Biome>> overworld = b -> !category(b, Biome.BiomeCategory.NETHER) && !category(b, Biome.BiomeCategory.THEEND) && !category(b, Biome.BiomeCategory.NONE), ocean = tag(BiomeTags.IS_OCEAN), cold = c -> c.value().getBaseTemperature() < 0.15F;
		Predicate<Holder<Biome>> forest = tag(BiomeTags.IS_FOREST);
		add("stone_clusters", "cluster_limestone", Decoration.UNDERGROUND_ORES, ocean.or(in(Biomes.SWAMP)));
		add("stone_clusters", "cluster_jasper", Decoration.UNDERGROUND_ORES, tag(BiomeTags.IS_BADLANDS).or(in(Biomes.DESERT)));
		add("stone_clusters", "cluster_shale", Decoration.UNDERGROUND_ORES, overworld.and(cold).and(ocean.negate()));
		add("stone_clusters", "cluster_calcite", Decoration.UNDERGROUND_ORES, tag(BiomeTags.IS_MOUNTAIN));
		add("stone_clusters", "cluster_myalite", Decoration.UNDERGROUND_ORES, in(Biomes.END_HIGHLANDS));
		add("permafrost", "permafrost_peaks", Decoration.UNDERGROUND_ORES, in(Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS));
		add("permafrost", "permafrost_sea", Decoration.UNDERGROUND_ORES, in(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN));
		add("corundum", "corundum_growth", Decoration.UNDERGROUND_DECORATION, overworld.and(ocean.negate()));
		add("monster_boxes", "monster_box", Decoration.UNDERGROUND_DECORATION, overworld);
		add("nether_obsidian_spikes", "obsidian_spike", Decoration.SURFACE_STRUCTURES, tag(BiomeTags.IS_NETHER));
		add("spiral_spires", "spiral_spire", Decoration.SURFACE_STRUCTURES, in(Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS));
		add("fairy_rings", "fairy_ring_forest", Decoration.TOP_LAYER_MODIFICATION, forest);
		add("fairy_rings", "fairy_ring_plains", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS));
		add("fallen_logs", "fallen_oak", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.FOREST, Biomes.FLOWER_FOREST));
		add("fallen_logs", "fallen_birch", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST));
		add("fallen_logs", "fallen_spruce", Decoration.TOP_LAYER_MODIFICATION, tag(BiomeTags.IS_TAIGA));
		add("fallen_logs", "fallen_jungle", Decoration.TOP_LAYER_MODIFICATION, tag(BiomeTags.IS_JUNGLE));
		add("fallen_logs", "fallen_dark_oak", Decoration.TOP_LAYER_MODIFICATION, in(Biomes.DARK_FOREST));
		add("fallen_logs", "fallen_acacia", Decoration.TOP_LAYER_MODIFICATION, b -> category(b, Biome.BiomeCategory.SAVANNA));
		add("chorus_vegetation", "chorus_vegetation", Decoration.VEGETAL_DECORATION, in(Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS));
		add("trumpet_wood", "frost_trumpet_trees", Decoration.VEGETAL_DECORATION, in(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.TAIGA));
		add("trumpet_wood", "marsh_trumpet_trees", Decoration.VEGETAL_DECORATION, in(Biomes.SWAMP));
		add("trumpet_wood", "ember_trumpet_trees", Decoration.VEGETAL_DECORATION, b -> category(b, Biome.BiomeCategory.SAVANNA));
		add("trumpet_wood", "sun_trumpet_trees", Decoration.VEGETAL_DECORATION, in(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS));
		add("trumpet_wood", "mesa_trumpet_trees", Decoration.VEGETAL_DECORATION, tag(BiomeTags.IS_BADLANDS));
	}

	// ------------------------------------------------------------ viaducts

	/** Follows connected crystals from `start`; null when there is no usable way out. */
	public static Vec3 follow(Level l, BlockPos start, Random r) {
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
		Registry.register(Registry.FEATURE, PseudoQuark.id("special"), new SpecialFeature());
		Registry.register(Registry.BLOCKSTATE_PROVIDER_TYPES, PseudoQuark.id("azalea_log"), AzaleaLog.TYPE);
		// the game builds its worlds from what is registered in code; the data file with the same name then takes the place of this copy
		BuiltinRegistries.register(BuiltinRegistries.BIOME, WEALD, OverworldBiomes.lushCaves());
		biomes();
		Hooks.DEATH.add((e, source) -> {
			if (e.level instanceof ServerLevel l && PqAttachments.FROM_MONSTER_BOX.get(e, false) && Features.on("monster_boxes"))
				boxLoot(e, l, source);
		});
	}

	/** The extra drops, rolled the way the mob's own table is. */
	private static void boxLoot(LivingEntity e, ServerLevel l, DamageSource source) {
		LootContext.Builder b = new LootContext.Builder(l).withRandom(l.getRandom()).withParameter(LootContextParams.THIS_ENTITY, e).withParameter(LootContextParams.ORIGIN, e.position()).withParameter(LootContextParams.DAMAGE_SOURCE, source)
			.withOptionalParameter(LootContextParams.KILLER_ENTITY, source.getEntity()).withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, source.getDirectEntity());
		if (source.getEntity() instanceof Player p) b.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, p).withLuck(p.getLuck());
		l.getServer().getLootTables().get(PseudoQuark.id("gameplay/monster_box")).getRandomItems(b.create(LootContextParamSets.ENTITY), s -> e.spawnAtLocation(s));
	}

	/** One more choice in every pool of a vanilla table, or null. */
	public static LootPoolEntryContainer extraChoice(ResourceLocation table) {
		return table.equals(new ResourceLocation("chests/stronghold_library")) && Features.on("ashen_wood") ? LootItem.lootTableItem(Content.item("ashen_sapling")).build() : null;
	}
}
