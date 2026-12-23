package io.github.pseudoquark.world;

import com.mojang.serialization.Codec;
import io.github.pseudoquark.*;
import io.github.pseudoquark.block.SimpleBlocks;
import io.github.pseudoquark.platform.Platform;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureManager;

/**
 * The Glimmering Weald. Biomes of this version have no depth, so it is a wide cavern of its own deep under dry land instead of a
 * cave biome; `/locate pseudoquark:glimmering_weald` finds it.
 */
public final class WealdStructure extends StructureFeature<NoneFeatureConfiguration> {
	private static final StructurePieceType PIECE = Cavern::new;
	/** Lava fills caves up to 10; nothing reaches above TOP or closer than COVER to the surface or the sea floor. */
	private static final int BOTTOM = 12, TOP = 40, COVER = 10, REACH = 46;

	private WealdStructure(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	static ConfiguredStructureFeature<?, ?> register() {
		Registry.register(Registry.STRUCTURE_PIECE, PseudoQuark.id("glimmering_weald"), PIECE);
		WealdStructure s = new WealdStructure(NoneFeatureConfiguration.CODEC);
		ConfiguredStructureFeature<?, ?> weald = s.configured(NoneFeatureConfiguration.INSTANCE);
		Platform.structure(PseudoQuark.id("glimmering_weald"), s, NoneFeatureConfiguration.INSTANCE, 26, 9, 1617514);
		return Registry.register(BuiltinRegistries.CONFIGURED_STRUCTURE_FEATURE, PseudoQuark.id("glimmering_weald"), weald);
	}

	/** Not under the thin ground of a flat world, which knows no biomes' lists either. */
	@Override
	protected boolean isFeatureChunk(ChunkGenerator generator, BiomeSource biomes, long seed, WorldgenRandom random, int x, int z, Biome biome, ChunkPos start, NoneFeatureConfiguration config) {
		return Features.on("glimmering_weald") && generator.getBaseHeight((x << 4) + 8, (z << 4) + 8, Heightmap.Types.OCEAN_FLOOR_WG) > TOP;
	}

	@Override
	public StructureStartFactory<NoneFeatureConfiguration> getStartFactory() {
		return Start::new;
	}

	public static final class Start extends StructureStart<NoneFeatureConfiguration> {
		Start(StructureFeature<NoneFeatureConfiguration> feature, int x, int z, BoundingBox box, int references, long seed) {
			super(feature, x, z, box, references, seed);
		}

		@Override
		public void generatePieces(RegistryAccess registries, ChunkGenerator generator, StructureManager templates, int x, int z, Biome biome, NoneFeatureConfiguration config) {
			pieces.add(new Cavern(new BlockPos((x << 4) + 8, 20 + random.nextInt(4), (z << 4) + 8), random.nextLong()));
			calculateBoundingBox();
		}
	}

	/** The whole cavern; the game asks for one chunk of it at a time, so every choice depends on the seed and the place alone. */
	public static final class Cavern extends StructurePiece {
		private record Room(double x, double y, double z, double wide, double high) {}

		private final BlockPos centre;
		private final long seed;
		private final List<Room> rooms = new ArrayList<>();
		private final List<BlockPos> pools = new ArrayList<>();

		Cavern(BlockPos centre, long seed) {
			super(PIECE, 0);
			this.centre = centre;
			this.seed = seed;
			boundingBox = new BoundingBox(centre.getX() - REACH, BOTTOM - 2, centre.getZ() - REACH, centre.getX() + REACH, TOP, centre.getZ() + REACH);
			plan();
		}

		public Cavern(StructureManager templates, CompoundTag in) {
			super(PIECE, in);
			centre = new BlockPos(in.getInt("x"), in.getInt("y"), in.getInt("z"));
			seed = in.getLong("seed");
			plan();
		}

		@Override
		protected void addAdditionalSaveData(CompoundTag out) {
			out.putInt("x", centre.getX());
			out.putInt("y", centre.getY());
			out.putInt("z", centre.getZ());
			out.putLong("seed", seed);
		}

		private void plan() {
			Random r = new Random(seed);
			rooms.add(new Room(centre.getX(), centre.getY(), centre.getZ(), 17 + r.nextInt(6), 9 + r.nextInt(3)));
			double turn = r.nextDouble() * 6.28;
			for (int i = 0; i < 7; i++) {
				double a = turn + i * 6.28 / 7 + r.nextDouble() * 0.6, far = 15 + r.nextInt(15), wide = Math.min(8 + r.nextInt(7), REACH - 3 - far);
				rooms.add(new Room(centre.getX() + Math.cos(a) * far, centre.getY() + r.nextInt(6) - 2, centre.getZ() + Math.sin(a) * far, wide, 5 + r.nextInt(4)));
				if (i % 2 == 0) pools.add(new BlockPos(centre.getX() + Math.cos(a) * far, 0, centre.getZ() + Math.sin(a) * far));
			}
		}

		/** Below 1: inside of the cavern. */
		private double depth(int x, int y, int z) {
			double best = 9;
			for (Room o : rooms) {
				double dx = (x - o.x) / o.wide, dy = (y - o.y) / (y < o.y ? o.high * 0.7 : o.high), dz = (z - o.z) / o.wide;
				best = Math.min(best, dx * dx + dy * dy + dz * dz);
			}
			return best + 0.16 * Math.sin(x * 0.45 + seed % 7) * Math.cos(z * 0.4 + y * 0.35) + 0.06 * Math.sin(y * 1.1 + x * 0.9 - z * 0.8);
		}

		private static boolean stone(BlockState s) {
			return SpecialFeature.deep(s) || s.is(Blocks.DIRT) || s.is(Blocks.GRAVEL);
		}

		private static boolean dry(WorldGenLevel l, BlockPos p) {
			for (Direction d : Direction.values()) if (!l.getFluidState(p.relative(d)).isEmpty()) return false;
			return true;
		}

		@Override
		public boolean postProcess(WorldGenLevel l, StructureFeatureManager structures, ChunkGenerator generator, Random ignored, BoundingBox part, ChunkPos chunk, BlockPos origin) {
			int x0 = Math.max(part.x0, boundingBox.x0), x1 = Math.min(part.x1, boundingBox.x1), z0 = Math.max(part.z0, boundingBox.z0), z1 = Math.min(part.z1, boundingBox.z1);
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
				Random r = new Random(seed ^ x * 341873128712L ^ z * 132897987541L);
				int top = Math.min(TOP, l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - COVER);
				for (int y = BOTTOM; y <= top; y++) {
					double d = depth(x, y, z);
					if (d >= 1.3) continue;
					BlockState s = l.getBlockState(p.set(x, y, z));
					if (d < 1 && stone(s) && dry(l, p)) l.setBlock(p, Blocks.CAVE_AIR.defaultBlockState(), 2);
					else if (SpecialFeature.deep(s) && r.nextInt(70) == 0) l.setBlock(p, Blocks.LAPIS_ORE.defaultBlockState(), 2);
				}
			}
			for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) furnish(l, x, z, new Random(~seed ^ x * 132897987541L ^ z * 341873128712L));
			return true;
		}

		private void furnish(WorldGenLevel l, int x, int z, Random r) {
			boolean pool = pools.stream().anyMatch(q -> (q.getX() - x) * (q.getX() - x) + (q.getZ() - z) * (q.getZ() - z) < 20);
			for (int y = BOTTOM; y < TOP; y++) {
				BlockPos p = new BlockPos(x, y, z), below = p.below();
				if (depth(x, y, z) >= 1 || !l.isEmptyBlock(p) || !SpecialFeature.deep(l.getBlockState(below))) continue;
				if (pool && holds(l, below)) {
					l.setBlock(below, Blocks.WATER.defaultBlockState(), 2);
					if (SpecialFeature.deep(l.getBlockState(below.below()))) l.setBlock(below.below(), Blocks.CLAY.defaultBlockState(), 2);
				} else if (r.nextInt(60) == 0 && SimpleBlocks.GlowMushroom.growGiant(l, p, r)) return;
				else if (r.nextInt(9) == 0) l.setBlock(p, Content.block("glow_mushroom").defaultBlockState(), 2);
			}
		}

		/** Water stays where it is put. */
		private static boolean holds(WorldGenLevel l, BlockPos p) {
			for (Direction d : Direction.values()) if (d != Direction.UP && l.getFluidState(p.relative(d)).isEmpty() && !l.getBlockState(p.relative(d)).isSolidRender(l, p.relative(d))) return false;
			return true;
		}
	}
}
