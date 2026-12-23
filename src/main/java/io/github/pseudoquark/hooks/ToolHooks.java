package io.github.pseudoquark.hooks;

import io.github.pseudoquark.item.ItemData;
import io.github.pseudoquark.platform.Hooks;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import io.github.pseudoquark.*;
import io.github.pseudoquark.item.PqItems;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.Tag;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.RandomPos;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.phys.*;

public final class ToolHooks {
	private static final Tag<Block> REDIRECTORS = net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("beacon_redirectors"));
	private static final Tag<Block> PIKES = net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("skull_pikes")), POSTS = net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("skull_pike_posts"));
	private static final Tag<EntityType<?>> FEARLESS = net.fabricmc.fabric.api.tag.TagRegistry.entityType(PseudoQuark.id("ignores_skull_pikes"));
	private static final List<String> DISCS = Java8.list("drips", "ocean", "rain", "wind", "fire", "clock", "crickets", "packed_ice");

	private ToolHooks() {}

	// ------------------------------------------------------------ ancient tomes

	/** The item (or enchanted book) with the tome's enchantment raised one level, or EMPTY when they do not match. */
	public static ItemStack applyTome(ItemStack item, ItemStack tome) {
		Enchantment e = PqItems.TOME.get(tome);
		if (e == null || item.isEmpty() || PqItems.TOME.on(item) || !Features.on("ancient_tomes")) return ItemStack.EMPTY;
		Map<Enchantment, Integer> all = ItemData.enchantments(item);
		int level = all.getOrDefault(e, 0);
		// upgrades an existing enchantment only, one step past the vanilla maximum at most
		if (level == 0 || level > e.getMaxLevel()) return ItemStack.EMPTY;
		ItemStack out = item.copy();
		all.put(e, level + 1);
		ItemData.enchantments(out, all);
		return out;
	}

	// ------------------------------------------------------------ beacons

	/** One straight piece of a redirected beam. */
	public record Beam(BlockPos from, Direction dir, int length, int color, float strength) {}

	/** Null when no crystal is hit (vanilla handles the beam), empty when the redirected beam never reaches the sky. */
	public static List<Beam> trace(Level level, BlockPos beacon) {
		if (!Features.on("beacon_redirection")) return null;
		int max = Features.opt("beacon_redirection", "max_segments");
		List<Beam> out = new ArrayList<>();
		Set<BlockPos> turned = new HashSet<>();
		BlockPos.MutableBlockPos at = beacon.mutable();
		BlockPos start = beacon;
		Direction dir = Direction.UP;
		int color = -1, length = 1;
		float strength = 1;
		for (int i = 0; i < 1024; i++) {
			at.move(dir);
			if (dir == Direction.UP && at.getY() > level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ())) {
				if (turned.isEmpty()) return null;
				out.add(new Beam(start, dir, 1024, color, strength));
				return out;
			}
			if (Level.isOutsideBuildHeight(at) || !level.isLoaded(at)) return turned.isEmpty() ? null : Java8.list();
			BlockState s = level.getBlockState(at);
			int next = color;
			if (s.is(REDIRECTORS)) {
				Direction to = s.getValue(io.github.pseudoquark.block.SimpleBlocks.Cluster.FACING);
				if (to != dir) {
					if (to == dir.getOpposite() || !turned.add(at.immutable()) || out.size() + 1 >= max) return Java8.list();
					out.add(new Beam(start, dir, length, color, strength));
					start = at.immutable();
					dir = to;
					length = 0;
				}
				next = mix(color, crystalColor(s));
			} else if (s.getBlock() instanceof BeaconBeamBlock b && !(b instanceof io.github.pseudoquark.block.SimpleBlocks.CrystalLamp && !s.getValue(RedstoneLampBlock.LIT))) {
				next = mix(color, io.github.pseudoquark.block.SimpleBlocks.CrystalLamp.beam(b));
				if (s.getBlock() instanceof StainedGlassBlock || s.getBlock() instanceof StainedGlassPaneBlock) strength = Math.max(0.25F, strength * 0.75F);
			} else if (s.getLightBlock(level, at) >= 15 && !s.is(Blocks.BEDROCK)) return turned.isEmpty() ? null : Java8.list();
			if (next != color) {
				if (length > 0) out.add(new Beam(start, dir, length, color, strength));
				if (length > 0) start = at.immutable();
				length = 0;
				color = next;
			}
			length++;
		}
		return turned.isEmpty() ? null : Java8.list();
	}

	private static int mix(int a, int b) {
		return a == -1 ? 0xFF000000 | b : 0xFF000000 | average(a, b, 16) | average(a, b, 8) | average(a, b, 0);
	}

	private static int average(int a, int b, int shift) {
		return ((a >> shift & 255) + (b >> shift & 255)) / 2 << shift;
	}

	private static int crystalColor(BlockState s) {
		Content.Entry e = Content.ENTRIES.get(Registry.BLOCK.getKey(s.getBlock()).getPath());
		return e != null && e.json().has("rgb") ? Integer.parseInt(e.json().get("rgb").getAsString(), 16) : 0xB38EF3;
	}

	/** Implemented by the beacon block entity. */
	public interface RedirectedBeacon {
		List<Beam> pseudoquark$beams();
	}

	// ------------------------------------------------------------ skull pikes

	private static final class FleePike extends Goal {
		private final PathfinderMob mob;
		private Vec3 to;

		FleePike(PathfinderMob mob) {
			this.mob = mob;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (mob.getRandom().nextInt(8) != 0 || !Features.on("skull_pikes") || mob.getType().is(FEARLESS)) return false;
			BlockPos pike = nearest(mob);
			if (pike == null) return false;
			Vec3 v = Vec3.atCenterOf(pike);
			to = RandomPos.getPosAvoid(mob, 12, 5, v);
			return to != null && to.distanceToSqr(v) > mob.distanceToSqr(v);
		}

		@Override
		public void start() {
			mob.setTarget(null);
			mob.getNavigation().moveTo(to.x, to.y, to.z, 1.2);
		}

		@Override
		public boolean canContinueToUse() {
			return !mob.getNavigation().isDone();
		}
	}

	public static BlockPos nearest(Mob mob) {
		Level l = mob.level;
		int r = Features.opt("skull_pikes", "range");
		BlockPos me = mob.blockPosition();
		// skulls are block entities, so only those of the surrounding chunks need a look
		for (int cx = me.getX() - r >> 4; cx <= me.getX() + r >> 4; cx++) for (int cz = me.getZ() - r >> 4; cz <= me.getZ() + r >> 4; cz++) {
			if (!l.hasChunk(cx, cz)) continue;
			for (var e : l.getChunk(cx, cz).getBlockEntities().entrySet()) {
				if (!(e.getValue() instanceof SkullBlockEntity) || !e.getKey().closerThan(me, r + 0.5) || !l.getBlockState(e.getKey()).is(PIKES) || !l.getBlockState(e.getKey().below()).is(POSTS)) continue;
				BlockHitResult hit = l.clip(new ClipContext(mob.getEyePosition(1), Vec3.atLowerCornerOf(e.getKey()).add(0.5, 0.25, 0.5), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mob));
				if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(e.getKey())) return e.getKey();
			}
		}
		return null;
	}

	// ------------------------------------------------------------ loot

	private static final com.google.gson.Gson LOOT = Deserializers.createLootTableSerializer().create();

	private static LootTable read(String name) {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(ToolHooks.class.getResourceAsStream("/pseudoquark_inject/" + name + ".json")), StandardCharsets.UTF_8)) {
			return LOOT.fromJson(r, LootTable.class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<String> extra(String path) {
		List<String> out = new ArrayList<>();
		if (path.startsWith("blocks/") && Features.on("glass_shards")) {
			String b = path.substring(7);
			if (b.equals("glass")) out.add("clear_shard");
			else if (b.endsWith("_stained_glass")) out.add(b.replace("_stained_glass", "_shard"));
		}
		if (Features.on("ancient_tomes")) {
			if (path.equals("chests/simple_dungeon")) out.add("tome_dungeon");
			if (path.equals("chests/stronghold_library")) out.add("tome_library");
		}
		if (Features.on("runic_etching")) {
			if (path.equals("chests/simple_dungeon")) out.add("rune_dungeon");
			if (path.equals("chests/desert_pyramid") || path.equals("chests/jungle_temple")) out.add("rune_temple");
			if (path.equals("chests/nether_bridge")) out.add("rune_fortress");
		}
		return out;
	}

	// ------------------------------------------------------------ registration

	private static InteractionResult useItem(Player p, Level l, InteractionHand hand) {
		ItemStack s = p.getItemInHand(hand);
		if (p.isSpectator() || !(s.getItem() == Items.GLASS_BOTTLE) || l.dimension() != Level.OVERWORLD || !Features.on("bottled_cloud")) return InteractionResult.PASS;
		double y = p.getEyeY();
		if (y < Features.opt("bottled_cloud", "min_y") || y > Features.opt("bottled_cloud", "max_y") || p.pick(ItemData.reach(p), 1, true).getType() != HitResult.Type.MISS) return InteractionResult.PASS;
		if (!l.isClientSide()) {
			p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, new ItemStack(Content.item("bottled_cloud"))));
			l.playSound(null, p.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1, 1);
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult useEntity(Player p, Level l, InteractionHand hand, Entity e) {
		ItemStack s = p.getItemInHand(hand);
		if (p.isSpectator() || !(s.getItem() == Items.BUCKET) || !(e instanceof Slime slime) || e.getType() != EntityType.SLIME || slime.getSize() != 1 || !slime.isAlive() || !Features.on("slime_bucket")) return InteractionResult.PASS;
		if (!l.isClientSide()) {
			ItemStack out = new ItemStack(Content.item("slime_bucket"));
			if (slime.hasCustomName()) ItemData.name(out, slime.getCustomName());
			p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, out, false));
			l.playSound(null, slime.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 1, 1);
			slime.remove();
		}
		return InteractionResult.SUCCESS;
	}

	/** Held or hotbar pouches with the same seeds swallow picked-up ones. */
	public static void absorb(Player p, ItemStack seeds) {
		if (!Features.on("seed_pouch") || !PqItems.SeedPouch.isSeed(seeds)) return;
		for (InteractionHand h : InteractionHand.values()) {
			ItemStack pouch = p.getItemInHand(h);
			if (pouch.getItem() instanceof PqItems.SeedPouch && PqItems.SEEDS.on(pouch)) PqItems.SeedPouch.insert(pouch, seeds);
		}
	}

	public static void init() {
		Hooks.USE_ITEM.add(ToolHooks::useItem);
		Hooks.USE_ENTITY.add(ToolHooks::useEntity);
		Hooks.ENTITY_LOAD.add((e, l) -> {
			if (e instanceof PathfinderMob m && e instanceof Enemy) m.goalSelector.addGoal(1, new FleePike(m));
		});
		Hooks.DEATH.add((e, source) -> {
			if (e instanceof Spider && source.getEntity() instanceof AbstractSkeleton && e.level instanceof ServerLevel l && Features.on("ambience_discs"))
				e.spawnAtLocation(new ItemStack(Content.item("music_disc_" + DISCS.get(l.getRandom().nextInt(DISCS.size())))));
		});
		Hooks.EXTRA_LOOT.add((table, out) -> {
			for (String name : extra(table.getPath())) for (LootPool pool : read(name).pools) out.accept(pool);
		});
	}

	/** Enchantments an item takes although vanilla would refuse: this version decides by the class of the item. */
	public static boolean alsoTakes(ItemStack stack, Enchantment e) {
		return stack.getItem() == Content.item("pickarang") && (e == Enchantments.PIERCING || e.category == EnchantmentCategory.DIGGER);
	}
}
