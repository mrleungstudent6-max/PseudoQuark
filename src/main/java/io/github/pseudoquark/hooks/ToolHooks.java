package io.github.pseudoquark.hooks;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import io.github.pseudoquark.*;
import io.github.pseudoquark.item.PqItems;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.spider.Spider;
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
	private static final TagKey<Block> REDIRECTORS = TagKey.create(Registries.BLOCK, PseudoQuark.id("beacon_redirectors"));
	private static final TagKey<Block> PIKES = TagKey.create(Registries.BLOCK, PseudoQuark.id("skull_pikes")), POSTS = TagKey.create(Registries.BLOCK, PseudoQuark.id("skull_pike_posts"));
	private static final TagKey<EntityType<?>> FEARLESS = TagKey.create(Registries.ENTITY_TYPE, PseudoQuark.id("ignores_skull_pikes"));
	private static final List<String> DISCS = List.of("drips", "ocean", "rain", "wind", "fire", "clock", "crickets", "packed_ice");

	private ToolHooks() {}

	// ------------------------------------------------------------ ancient tomes

	/** The item (or enchanted book) with the tome's enchantment raised one level, or EMPTY when they do not match. */
	public static ItemStack applyTome(ItemStack item, ItemStack tome) {
		Holder<Enchantment> e = tome.get(PqItems.TOME);
		if (e == null || item.isEmpty() || item.has(PqItems.TOME) || !Features.on("ancient_tomes")) return ItemStack.EMPTY;
		int level = EnchantmentHelper.getEnchantmentsForCrafting(item).getLevel(e);
		// upgrades an existing enchantment only, one step past the vanilla maximum at most
		if (level == 0 || level > e.value().getMaxLevel()) return ItemStack.EMPTY;
		ItemStack out = item.copy();
		EnchantmentHelper.updateEnchantments(out, m -> m.set(e, level + 1));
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
			if (level.isOutsideBuildHeight(at) || !level.isLoaded(at)) return turned.isEmpty() ? null : List.of();
			BlockState s = level.getBlockState(at);
			int next = color;
			if (s.is(REDIRECTORS)) {
				Direction to = s.getValue(AmethystClusterBlock.FACING);
				if (to != dir) {
					if (to == dir.getOpposite() || !turned.add(at.immutable()) || out.size() + 1 >= max) return List.of();
					out.add(new Beam(start, dir, length, color, strength));
					start = at.immutable();
					dir = to;
					length = 0;
				}
				next = mix(color, crystalColor(s));
			} else if (s.getBlock() instanceof BeaconBeamBlock b && !(b instanceof io.github.pseudoquark.block.SimpleBlocks.CrystalLamp && !s.getValue(RedstoneLampBlock.LIT))) {
				next = mix(color, b.getColor());
				if (s.getBlock() instanceof StainedGlassBlock || s.getBlock() instanceof StainedGlassPaneBlock) strength = Math.max(0.25F, strength * 0.75F);
			} else if (s.getLightDampening() >= 15 && !s.is(Blocks.BEDROCK)) return turned.isEmpty() ? null : List.of();
			if (next != color) {
				if (length > 0) out.add(new Beam(start, dir, length, color, strength));
				if (length > 0) start = at.immutable();
				length = 0;
				color = next;
			}
			length++;
		}
		return turned.isEmpty() ? null : List.of();
	}

	private static int mix(int a, int b) {
		return a == -1 ? 0xFF000000 | b : ARGB.average(a, 0xFF000000 | b);
	}

	private static int crystalColor(BlockState s) {
		Content.Entry e = Content.ENTRIES.get(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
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
			if (mob.getRandom().nextInt(reducedTickDelay(8)) != 0 || !Features.on("skull_pikes") || mob.is(FEARLESS)) return false;
			BlockPos pike = nearest(mob);
			if (pike == null) return false;
			Vec3 v = Vec3.atCenterOf(pike);
			to = DefaultRandomPos.getPosAway(mob, 12, 5, v);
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
		Level l = mob.level();
		int r = Features.opt("skull_pikes", "range");
		BlockPos me = mob.blockPosition();
		// skulls are block entities, so only those of the surrounding chunks need a look
		for (int cx = me.getX() - r >> 4; cx <= me.getX() + r >> 4; cx++) for (int cz = me.getZ() - r >> 4; cz <= me.getZ() + r >> 4; cz++) {
			if (!l.hasChunk(cx, cz)) continue;
			for (var e : l.getChunk(cx, cz).getBlockEntities().entrySet()) {
				if (!(e.getValue() instanceof SkullBlockEntity) || !e.getKey().closerThan(me, r + 0.5) || !l.getBlockState(e.getKey()).is(PIKES) || !l.getBlockState(e.getKey().below()).is(POSTS)) continue;
				BlockHitResult hit = l.clip(new ClipContext(mob.getEyePosition(), Vec3.atLowerCornerWithOffset(e.getKey(), 0.5, 0.25, 0.5), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mob));
				if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(e.getKey())) return e.getKey();
			}
		}
		return null;
	}

	// ------------------------------------------------------------ loot

	private static LootTable read(String name, HolderLookup.Provider registries) {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(ToolHooks.class.getResourceAsStream("/pseudoquark_inject/" + name + ".json")), StandardCharsets.UTF_8)) {
			return LootTable.DIRECT_CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), JsonParser.parseReader(r)).getOrThrow();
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
		if (p.isSpectator() || !s.is(Items.GLASS_BOTTLE) || l.dimension() != Level.OVERWORLD || !Features.on("bottled_cloud")) return InteractionResult.PASS;
		double y = p.getEyeY();
		if (y < Features.opt("bottled_cloud", "min_y") || y > Features.opt("bottled_cloud", "max_y") || p.pick(p.blockInteractionRange(), 1, true).getType() != HitResult.Type.MISS) return InteractionResult.PASS;
		if (!l.isClientSide()) {
			p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, new ItemStack(Content.item("bottled_cloud"))));
			l.playSound(null, p.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1, 1);
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult useEntity(Player p, Level l, InteractionHand hand, Entity e) {
		ItemStack s = p.getItemInHand(hand);
		if (p.isSpectator() || !s.is(Items.BUCKET) || !(e instanceof Slime slime) || e.getType() != EntityTypes.SLIME || slime.getSize() != 1 || !slime.isAlive() || !Features.on("slime_bucket")) return InteractionResult.PASS;
		if (!l.isClientSide()) {
			ItemStack out = new ItemStack(Content.item("slime_bucket"));
			if (slime.hasCustomName()) out.set(DataComponents.CUSTOM_NAME, slime.getCustomName());
			p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, out, false));
			l.playSound(null, slime.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 1, 1);
			slime.discard();
		}
		return InteractionResult.SUCCESS;
	}

	/** Held or hotbar pouches with the same seeds swallow picked-up ones. */
	public static void absorb(Player p, ItemStack seeds) {
		if (!Features.on("seed_pouch") || !PqItems.SeedPouch.isSeed(seeds)) return;
		for (InteractionHand h : InteractionHand.values()) {
			ItemStack pouch = p.getItemInHand(h);
			if (pouch.getItem() instanceof PqItems.SeedPouch && pouch.has(PqItems.SEEDS)) PqItems.SeedPouch.insert(pouch, seeds);
		}
	}

	public static void init() {
		UseItemCallback.EVENT.register(ToolHooks::useItem);
		UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> useEntity(p, l, hand, e));
		ServerEntityEvents.ENTITY_LOAD.register((e, l) -> {
			if (e instanceof PathfinderMob m && e instanceof Enemy) m.getGoalSelector().addGoal(1, new FleePike(m));
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
			if (e instanceof Spider && source.getEntity() instanceof AbstractSkeleton && e.level() instanceof ServerLevel l && Features.on("ambience_discs"))
				e.spawnAtLocation(l, new ItemStack(Content.item("music_disc_" + DISCS.get(l.getRandom().nextInt(DISCS.size())))));
		});
		EnchantmentEvents.ALLOW_ENCHANTING.register((e, stack, context) -> stack.is(Content.item("pickarang")) && e.is(Enchantments.PIERCING) ? TriState.TRUE : TriState.DEFAULT);
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (!key.identifier().getNamespace().equals("minecraft") || !source.isBuiltin()) return;
			for (String name : extra(key.identifier().getPath())) builder.pools(read(name, registries).pools);
		});
	}
}
