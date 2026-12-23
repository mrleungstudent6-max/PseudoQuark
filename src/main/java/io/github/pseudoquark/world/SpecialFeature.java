package io.github.pseudoquark.world;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/**
 * The hand-written generators. Every random choice comes from the feature's own RandomSource (same seed, same world) and nothing is
 * written further than 15 blocks from the origin, so chunk order matters no more than it does for vanilla decorations.
 */
public final class SpecialFeature extends Feature<SpecialFeature.Config> {
	public record Config(String kind, Optional<Block> block) implements FeatureConfiguration {}

	private static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("kind").forGetter(Config::kind),
		BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("block").forGetter(Config::block)
	).apply(i, Config::new));
	private static final List<String> CORUNDUM = List.of("red", "orange", "yellow", "green", "blue", "indigo", "violet", "white", "black");

	public SpecialFeature() {
		super(CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<Config> c) {
		WorldGenLevel l = c.level();
		RandomSource r = c.random();
		BlockPos o = c.origin();
		Optional<Block> block = c.config().block();
		return switch (c.config().kind()) {
			case "cluster" -> cluster(l, r, o, block);
			case "corundum_growth" -> corundum(l, r, o);
			case "monster_box" -> monsterBox(l, r, o);
			case "fairy_ring" -> fairyRing(l, r, o);
			case "fallen_log" -> fallenLog(l, r, o, block);
			case "water_petals" -> waterPetals(l, r, o);
			case "chorus_vegetation" -> chorus(l, r, o);
			case "spiral_spire" -> spire(l, r, o);
			case "obsidian_spike" -> spike(l, r, o);
			case "weald_floor" -> wealdFloor(l, r, o);
			case "weald_giant" -> {
				BlockPos f = floor(l, o, 12);
				yield f != null && deep(l.getBlockState(f.below())) && io.github.pseudoquark.block.SimpleBlocks.GlowMushroom.growGiant(l, f, r);
			}
			default -> throw new IllegalStateException("Unknown generator " + c.config().kind());
		};
	}

	private static boolean deep(BlockState s) {
		return s.is(BlockTags.BASE_STONE_OVERWORLD);
	}

	/** First free block above a solid floor, searching downwards from an air block. */
	private static BlockPos floor(LevelReader l, BlockPos from, int depth) {
		if (!l.isEmptyBlock(from)) return null;
		BlockPos.MutableBlockPos p = from.mutable();
		for (int i = 0; i < depth; i++) {
			p.move(Direction.DOWN);
			if (p.getY() <= l.getMinY()) return null;
			BlockState s = l.getBlockState(p);
			if (s.isAir()) continue;
			return s.isFaceSturdy(l, p, Direction.UP) ? p.above() : null;
		}
		return null;
	}

	/** Lumpy ellipsoid that replaces natural stone only, so ores and vanilla stone veins stay. */
	private boolean cluster(WorldGenLevel l, RandomSource r, BlockPos o, Optional<Block> block) {
		Block b = block.orElseThrow();
		String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
		if (Features.opt("stone_clusters", id) == 0 || r.nextInt(Math.max(1, Features.opt("stone_clusters", "rarity"))) != 0) return false;
		int max = Math.clamp(Features.opt("stone_clusters", "size"), 3, 14);
		double rx = max * (0.6 + r.nextDouble() * 0.4), ry = max * (0.4 + r.nextDouble() * 0.4), rz = max * (0.6 + r.nextDouble() * 0.4), a = r.nextDouble() * 6.28, c = r.nextDouble() * 6.28;
		boolean end = id.equals("myalite"), any = false;
		BlockState s = b.defaultBlockState();
		for (BlockPos p : BlockPos.betweenClosed(o.offset(-max, -max, -max), o.offset(max, max, max))) {
			double x = (p.getX() - o.getX()) / rx, y = (p.getY() - o.getY()) / ry, z = (p.getZ() - o.getZ()) / rz;
			if (x * x + y * y + z * z > 0.82 + 0.18 * Math.sin(p.getX() * 0.7 + a) * Math.cos(p.getZ() * 0.6 + p.getY() * 0.5 + c) || l.isOutsideBuildHeight(p)) continue;
			BlockState old = l.getBlockState(p);
			if (end ? !old.is(Blocks.END_STONE) : !deep(old)) continue;
			l.setBlock(p, s, 2);
			any = true;
		}
		return any;
	}

	private static boolean corundum(WorldGenLevel l, RandomSource r, BlockPos o) {
		BlockPos center = floor(l, o, 16);
		if (center == null || !deep(l.getBlockState(center.below()))) return false;
		Block crystal = Content.block(CORUNDUM.get(r.nextInt(CORUNDUM.size())) + "_corundum"), cluster = io.github.pseudoquark.block.CorundumBlock.cluster(crystal);
		int max = Math.max(1, Features.opt("corundum", "max_height"));
		for (int i = 0; i < 14; i++) {
			BlockPos p = floor(l, center.offset(r.nextInt(7) - 3, 3, r.nextInt(7) - 3), 7);
			if (p == null || !deep(l.getBlockState(p.below()))) continue;
			int h = r.nextInt(max + 1);
			for (int y = 0; y < h && l.isEmptyBlock(p); y++, p = p.above()) l.setBlock(p, crystal.defaultBlockState(), 2);
			if (l.isEmptyBlock(p)) l.setBlock(p, cluster.defaultBlockState(), 2);
			if (h == 0) continue;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos side = p.below().relative(d);
				if (r.nextInt(3) == 0 && l.isEmptyBlock(side)) l.setBlock(side, cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, d), 2);
			}
		}
		return true;
	}

	private static boolean monsterBox(WorldGenLevel l, RandomSource r, BlockPos o) {
		BlockPos p = floor(l, o, 10);
		if (p == null || r.nextInt(3) != 0) return false;
		l.setBlock(p, Content.block("monster_box").defaultBlockState(), 2);
		return true;
	}

	private static boolean fairyRing(WorldGenLevel l, RandomSource r, BlockPos o) {
		Block[] flowers = {Blocks.POPPY, Blocks.DANDELION, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY, Blocks.ALLIUM};
		Block flower = flowers[r.nextInt(flowers.length)];
		List<BlockPos> ring = new ArrayList<>();
		for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
			int d = x * x + z * z;
			if (d < 7 || d > 10) continue;
			BlockPos p = l.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, o.offset(x, 0, z));
			while (p.getY() > o.getY() - 3 && l.getBlockState(p.below()).canBeReplaced() && l.getFluidState(p.below()).isEmpty()) p = p.below();
			if (Math.abs(p.getY() - o.getY()) > 2 || !l.getBlockState(p.below()).is(Blocks.GRASS_BLOCK) || !l.getBlockState(p).canBeReplaced()) return false;
			ring.add(p);
		}
		for (BlockPos p : ring) l.setBlock(p, flower.defaultBlockState(), 2);
		boolean diamond = r.nextInt(100) < Features.opt("fairy_rings", "diamond_percent");
		for (int y = 3, left = 3; y < 14 && left > 0; y++) {
			BlockPos p = o.below(y);
			if (!deep(l.getBlockState(p))) continue;
			l.setBlock(p, (diamond ? Blocks.DIAMOND_ORE : Blocks.EMERALD_ORE).defaultBlockState(), 2);
			left--;
		}
		return true;
	}

	private boolean fallenLog(WorldGenLevel l, RandomSource r, BlockPos o, Optional<Block> block) {
		Block log = block.orElseThrow();
		if (Features.on("hollow_logs")) log = Content.block("hollow_" + BuiltInRegistries.BLOCK.getKey(log).getPath());
		Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
		int n = 4 + r.nextInt(3);
		// even ground without water or trees in the way
		for (int i = 0; i < n; i++) {
			BlockPos p = o.relative(d, i);
			if (!l.getBlockState(p).canBeReplaced() || !l.getFluidState(p).isEmpty() || !l.getBlockState(p.below()).is(BlockTags.DIRT) && !l.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)) return false;
		}
		for (int i = 0; i < n; i++) {
			BlockPos p = o.relative(d, i);
			l.setBlock(p, log.defaultBlockState().setValue(BlockStateProperties.AXIS, d.getAxis()), 2);
			if (!l.isEmptyBlock(p.above()) && !l.getBlockState(p.above()).canBeReplaced()) continue;
			int pick = r.nextInt(10);
			if (pick < 5) l.setBlock(p.above(), Blocks.MOSS_CARPET.defaultBlockState(), 2);
			else if (pick == 5) l.setBlock(p.above(), (r.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState(), 2);
			else l.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
		}
		return true;
	}

	private static boolean waterPetals(WorldGenLevel l, RandomSource r, BlockPos o) {
		boolean near = false;
		for (int[] d : new int[][]{{0, 0}, {14, 0}, {-14, 0}, {0, 14}, {0, -14}}) near |= l.getBiome(o.offset(d[0], 0, d[1])).is(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE);
		if (!near) return false;
		int size = Math.clamp(Features.opt("cherry_grove_water_petals", "size"), 1, 7);
		boolean litter = Features.opt("cherry_grove_water_petals", "leaf_litter") != 0, any = false;
		for (int c = 0; c < Features.opt("cherry_grove_water_petals", "clusters"); c++) {
			BlockPos m = o.offset(r.nextInt(13) - 6, 0, r.nextInt(13) - 6);
			for (int i = 0; i < size * size; i++) {
				BlockPos p = new BlockPos(m.getX() + r.nextInt(size * 2 + 1) - size, 0, m.getZ() + r.nextInt(size * 2 + 1) - size);
				p = p.atY(l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, p.getX(), p.getZ()));
				if (!l.isEmptyBlock(p) || !l.getFluidState(p.below()).isSourceOfType(Fluids.WATER) || !l.getBlockState(p.below()).is(Blocks.WATER)) continue;
				Block b = litter && Content.ENTRIES.containsKey("cherry_leaf_carpet") ? Content.block("cherry_leaf_carpet") : Blocks.PINK_PETALS;
				BlockState s = b.defaultBlockState();
				if (s.hasProperty(FlowerBedBlock.AMOUNT)) s = s.setValue(FlowerBedBlock.AMOUNT, 1 + r.nextInt(4)).setValue(FlowerBedBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r));
				l.setBlock(p, s, 2);
				any = true;
			}
		}
		return any;
	}

	private static boolean chorus(WorldGenLevel l, RandomSource r, BlockPos o) {
		boolean any = false;
		for (int i = 0; i < 40; i++) {
			BlockPos p = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, o.offset(r.nextInt(15) - 7, 0, r.nextInt(15) - 7));
			BlockState s = Content.block(r.nextInt(4) == 0 ? "chorus_twist" : "chorus_weeds").defaultBlockState();
			if (!l.isEmptyBlock(p) || !s.canSurvive(l, p)) continue;
			l.setBlock(p, s, 2);
			any = true;
		}
		return any;
	}

	private static boolean spire(WorldGenLevel l, RandomSource r, BlockPos o) {
		if (!l.getBlockState(o.below()).is(Blocks.END_STONE)) return false;
		int h = 28 + r.nextInt(16);
		double turn = r.nextDouble() * 6.28;
		int sign = r.nextBoolean() ? 1 : -1;
		BlockState s = Blocks.OBSIDIAN.defaultBlockState();
		for (int y = -4; y < h; y++) {
			double t = Math.max(0, y) / (double) h, radius = 5.5 * (1 - t), thick = 2.6 - 1.8 * t, a = turn + sign * y * 0.33;
			double cx = Math.cos(a) * radius, cz = Math.sin(a) * radius;
			for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
				if ((x - cx) * (x - cx) + (z - cz) * (z - cz) > thick * thick) continue;
				BlockPos p = o.offset(x, y, z);
				if (l.isEmptyBlock(p) || l.getBlockState(p).is(Blocks.END_STONE)) l.setBlock(p, s, 2);
			}
		}
		BlockState crystal = Content.block("myalite_crystal").defaultBlockState();
		for (int y = h; y < h + 5; y++) l.setBlock(o.above(y), crystal, 2);
		for (Direction d : Direction.Plane.HORIZONTAL) for (int y = h; y < h + 1 + r.nextInt(3); y++) l.setBlock(o.above(y).relative(d), crystal, 2);
		return true;
	}

	private static boolean spike(WorldGenLevel l, RandomSource r, BlockPos o) {
		BlockPos.MutableBlockPos p = o.mutable();
		if (!l.getFluidState(p).is(FluidTags.LAVA)) return false;
		while (p.getY() > l.getMinY() + 2 && l.getFluidState(p).is(FluidTags.LAVA)) p.move(Direction.DOWN);
		boolean big = r.nextInt(5) == 0;
		int base = p.getY() - 1, top = o.getY() + (big ? 9 + r.nextInt(6) : 2 + r.nextInt(6)), crying = Features.opt("nether_obsidian_spikes", "crying_percent");
		double width = big ? 5.5 : 2.5 + r.nextDouble() * 1.5, leanX = (r.nextDouble() - 0.5) * 4, leanZ = (r.nextDouble() - 0.5) * 4;
		for (int y = base; y <= top; y++) {
			double t = (y - base) / (double) Math.max(1, top - base), rad = big ? width * (1 - t * 0.7) : width * (1 - t), cx = leanX * t * t, cz = leanZ * t * t;
			for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
				if ((x - cx) * (x - cx) + (z - cz) * (z - cz) > rad * rad) continue;
				BlockPos q = new BlockPos(o.getX() + x, y, o.getZ() + z);
				if (l.getBlockState(q).is(Blocks.BEDROCK) || !l.getBlockState(q).isAir() && !l.getFluidState(q).is(FluidTags.LAVA) && !l.getBlockState(q).is(BlockTags.BASE_STONE_NETHER)) continue;
				l.setBlock(q, (r.nextInt(100) < crying ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState(), 2);
			}
		}
		if (!big) return true;
		BlockPos tip = new BlockPos(o.getX() + (int) Math.round(leanX), top, o.getZ() + (int) Math.round(leanZ));
		if (r.nextInt(3) != 0) l.setBlock(tip, Blocks.GLOWSTONE.defaultBlockState(), 2);
		if (r.nextInt(2) == 0) {
			l.setBlock(tip.above(), Blocks.CHEST.defaultBlockState(), 2);
			RandomizableContainer.setBlockEntityLootTable(l, r, tip.above(), BuiltInLootTables.NETHER_BRIDGE);
			if (r.nextInt(2) == 0) {
				BlockPos in = tip.below(3);
				l.setBlock(in, Blocks.SPAWNER.defaultBlockState(), 2);
				if (l.getBlockEntity(in) instanceof SpawnerBlockEntity be) be.setEntityId(EntityTypes.BLAZE, r);
				for (Direction d : Direction.Plane.HORIZONTAL) l.setBlock(in.relative(d), Blocks.AIR.defaultBlockState(), 2);
			}
		}
		return true;
	}

	private static boolean wealdFloor(WorldGenLevel l, RandomSource r, BlockPos o) {
		boolean any = false;
		BlockState s = Content.block("glow_mushroom").defaultBlockState();
		for (int i = 0; i < 10; i++) {
			BlockPos p = floor(l, o.offset(r.nextInt(9) - 4, 0, r.nextInt(9) - 4), 10);
			if (p == null || !s.canSurvive(l, p)) continue;
			l.setBlock(p, s, 2);
			any = true;
		}
		return any;
	}
}
