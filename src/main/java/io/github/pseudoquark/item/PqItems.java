package io.github.pseudoquark.item;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.Nullable;

public final class PqItems {
	/** Marker: registered, but only obtainable with data (never listed bare in the creative tab). */
	public interface Hidden {}

	public record Seeds(Holder<Item> item, int count) {
		public static final Codec<Seeds> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("item").forGetter(Seeds::item), ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(Seeds::count)).apply(i, Seeds::new));
		public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Seeds> STREAM = StreamCodec.composite(ByteBufCodecs.holderRegistry(Registries.ITEM), Seeds::item, ByteBufCodecs.VAR_INT, Seeds::count, Seeds::new);
	}

	/** Search progress of a quill: step -1 = finished without result. */
	public record Quill(ResourceLocation biome, Optional<BlockPos> origin, int step) {
		public static final Codec<Quill> CODEC = RecordCodecBuilder.create(i -> i.group(ResourceLocation.CODEC.fieldOf("biome").forGetter(Quill::biome), BlockPos.CODEC.optionalFieldOf("origin").forGetter(Quill::origin), Codec.INT.optionalFieldOf("step", 0).forGetter(Quill::step)).apply(i, Quill::new));
	}

	public static DataComponentType<GlobalPos> ABACUS;
	public static DataComponentType<Seeds> SEEDS;
	public static DataComponentType<Unit> EXCITED;
	public static DataComponentType<Holder<Enchantment>> TOME;
	public static DataComponentType<Quill> QUILL;
	/** Portal a compass points to outside the Overworld. */
	public static DataComponentType<GlobalPos> COMPASS_TARGET;
	public static DataComponentType<Unit> ACTIVATED;
	/** Glint colour: RGB, or NO_GLINT / RAINBOW. */
	public static DataComponentType<Integer> RUNE;
	public static final int NO_GLINT = -1, RAINBOW = -2;

	private PqItems() {}

	private static <T> DataComponentType<T> comp(String id, UnaryOperator<DataComponentType.Builder<T>> b) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, PseudoQuark.id(id), b.apply(DataComponentType.builder()).build());
	}

	/** Which of the coloured glints comes closest to a rune's colour: the shade counts more than the brightness. */
	public static net.minecraft.world.item.DyeColor glint(int rune) {
		if (rune == 0x6A2AE0) return net.minecraft.world.item.DyeColor.PURPLE; // indigo corundum; blue has its own
		int[] a = shade(rune);
		return Arrays.stream(net.minecraft.world.item.DyeColor.values()).min(Comparator.comparingInt(d -> {
			int[] b = shade(d.getTextureDiffuseColor());
			int far = (a[3] - b[3]) * (a[3] - b[3]) / 4;
			for (int i = 0; i < 3; i++) far += (a[i] - b[i]) * (a[i] - b[i]);
			return far;
		})).orElseThrow();
	}

	/** Red, green and blue at full brightness, then the brightness. */
	private static int[] shade(int rgb) {
		int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, max = Math.max(1, Math.max(r, Math.max(g, b)));
		return new int[] {r * 255 / max, g * 255 / max, b * 255 / max, max};
	}

	/** Colour after adding dyes to one that may already have a colour, mixed the way leather armour does it. */
	public static int dye(Integer old, List<DyeColor> dyes) {
		int[] sum = new int[3];
		int bright = 0, n = 0;
		List<Integer> parts = new ArrayList<>();
		if (old != null) parts.add(old);
		for (DyeColor d : dyes) parts.add(d.getTextureDiffuseColor());
		for (int c : parts) {
			int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
			sum[0] += r;
			sum[1] += g;
			sum[2] += b;
			bright += Math.max(r, Math.max(g, b));
			n++;
		}
		int out = 0;
		float scale = (float) bright / n / Math.max(1, Math.max(sum[0] / n, Math.max(sum[1] / n, sum[2] / n)));
		for (int v : sum) out = out << 8 | Math.min(255, (int) (v / n * scale));
		return out;
	}

	public static void registerComponents() {
		ABACUS = comp("abacus", b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
		SEEDS = comp("seeds", b -> b.persistent(Seeds.CODEC).networkSynchronized(Seeds.STREAM));
		EXCITED = comp("excited", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
		TOME = comp("tome", b -> b.persistent(Enchantment.CODEC).networkSynchronized(Enchantment.STREAM_CODEC));
		QUILL = comp("quill", b -> b.persistent(Quill.CODEC));
		COMPASS_TARGET = comp("compass_target", b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
		ACTIVATED = comp("activated", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
		RUNE = comp("rune", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT));
	}

	/** The item that stands a sign on the floor (or hangs it from the ceiling) or puts it on a wall. */
	public static Item sign(String type, net.minecraft.world.level.block.Block block, net.minecraft.world.level.block.Block wall, Item.Properties p) {
		return type.equals("hanging_sign") ? new HangingSignItem(block, wall, p.stacksTo(16)) : new SignItem(p.stacksTo(16), block, wall);
	}

	private static Item dispensed(Item item, net.minecraft.core.dispenser.DispenseItemBehavior how) {
		net.minecraft.world.level.block.DispenserBlock.registerBehavior(item, how);
		return item;
	}

	public static Item create(String type, JsonObject j, Item.Properties p) {
		return switch (type) {
			case "item" -> j.has("name") ? new Item(p) {
				@Override
				public Component getName(ItemStack stack) {
					return Content.derivedName(j);
				}
			} : new Item(p);
			case "fruit" -> new Fruit(p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build()));
			case "abacus" -> new Abacus(p.stacksTo(1));
			case "trowel" -> new Trowel(p.stacksTo(1));
			case "seed_pouch" -> new SeedPouch(p.stacksTo(1));
			case "bottled_cloud" -> new BottledCloud(p.stacksTo(16));
			case "slime_bucket" -> new SlimeBucket(p.stacksTo(1).craftRemainder(Items.BUCKET));
			case "torch_arrow" -> new TorchArrowItem(p);
			case "tome" -> new Tome(p.stacksTo(1).rarity(Rarity.UNCOMMON));
			case "quill" -> new QuillItem(p.stacksTo(1));
			case "disc" -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, PseudoQuark.id(j.get("song").getAsString()))));
			case "pickarang" -> new PickarangItem(p.durability(800).rarity(Rarity.RARE));
			case "glass_item_frame" -> new FrameItem(p, false);
			case "glowing_glass_item_frame" -> new FrameItem(p, true);
			case "boat" -> dispensed(new PqBoatItem(io.github.pseudoquark.entity.PqEntities.BOATS.get(j.get("id").getAsString()), p.stacksTo(1)), new PqBoatItem.Dispense(io.github.pseudoquark.entity.PqEntities.BOATS.get(j.get("id").getAsString())));
			default -> throw new IllegalStateException("Unknown item type " + type);
		};
	}

	/** What `use` has to answer in this version: the outcome and whatever the hand holds now. */
	static InteractionResultHolder<ItemStack> result(Level l, Player p, InteractionHand hand, InteractionResult r) {
		return new InteractionResultHolder<>(r == InteractionResult.SUCCESS ? InteractionResult.sidedSuccess(l.isClientSide()) : r, p.getItemInHand(hand));
	}

	public static void addToTab(Item item, CreativeModeTab.Output out) {
		out.accept(new ItemStack(item));
	}

	static class Fruit extends Item {
		Fruit(Properties p) {
			super(p);
		}

		@Override
		public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
			if (level instanceof ServerLevel s) ExperienceOrb.award(s, e.position(), 2 + s.getRandom().nextInt(4));
			return super.finishUsingItem(stack, level, e);
		}
	}

	public static class Abacus extends Item {
		Abacus(Properties p) {
			super(p);
		}

		/** Length of the axis-aligned path between two blocks, or -1 when out of range. */
		public static int count(ItemStack stack, Level level, BlockPos to) {
			GlobalPos from = stack.get(ABACUS);
			if (from == null || from.dimension() != level.dimension()) return -1;
			int n = from.pos().distManhattan(to);
			return n > Features.opt("abacus", "range") ? -1 : n;
		}

		@Override
		public InteractionResult useOn(UseOnContext c) {
			if (!Features.on("abacus")) return InteractionResult.PASS;
			ItemStack s = c.getItemInHand();
			if (s.has(ABACUS)) s.remove(ABACUS);
			else s.set(ABACUS, GlobalPos.of(c.getLevel().dimension(), c.getClickedPos().immutable()));
			return InteractionResult.sidedSuccess(c.getLevel().isClientSide());
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			return result(level, player, hand, player.getItemInHand(hand).remove(ABACUS) != null ? InteractionResult.SUCCESS : InteractionResult.PASS);
		}
	}

	static class Trowel extends Item {
		Trowel(Properties p) {
			super(p);
		}

		@Override
		public InteractionResult useOn(UseOnContext c) {
			Player player = c.getPlayer();
			if (player == null || !Features.on("trowel")) return InteractionResult.PASS;
			List<Integer> slots = new ArrayList<>();
			for (int i = 0; i < 9; i++) if (player.getInventory().getItem(i).getItem() instanceof BlockItem) slots.add(i);
			if (slots.isEmpty()) return InteractionResult.PASS;
			if (c.getLevel().isClientSide()) return InteractionResult.SUCCESS;
			ItemStack stack = player.getInventory().getItem(slots.get(c.getLevel().getRandom().nextInt(slots.size())));
			// goes through Item.useOn so that other mods' placement rules, orientation and consumption stay in charge
			return stack.useOn(new UseOnContext(c.getLevel(), player, c.getHand(), stack, new BlockHitResult(c.getClickLocation(), c.getClickedFace(), c.getClickedPos(), c.isInside())));
		}
	}

	public static class SeedPouch extends Item {
		SeedPouch(Properties p) {
			super(p);
		}

		public static boolean isSeed(ItemStack s) {
			return s.getItem() instanceof BlockItem b && s.getComponentsPatch().isEmpty() && (b.getBlock() instanceof CropBlock || b.getBlock() instanceof StemBlock || b.getBlock() instanceof NetherWartBlock || b.getBlock() instanceof PitcherCropBlock);
		}

		/** Moves as much of `seeds` as fits into the pouch. */
		public static boolean insert(ItemStack pouch, ItemStack seeds) {
			if (!isSeed(seeds)) return false;
			Seeds in = pouch.get(SEEDS);
			if (in != null && !seeds.is(in.item())) return false;
			int have = in == null ? 0 : in.count(), n = Math.min(seeds.getCount(), Features.opt("seed_pouch", "max_items") - have);
			if (n <= 0) return false;
			pouch.set(SEEDS, new Seeds(seeds.getItemHolder(), have + n));
			seeds.shrink(n);
			return true;
		}

		public static ItemStack extract(ItemStack pouch, int max) {
			Seeds in = pouch.get(SEEDS);
			if (in == null) return ItemStack.EMPTY;
			int n = Math.min(max, Math.min(in.count(), in.item().value().getDefaultMaxStackSize()));
			if (n == in.count()) pouch.remove(SEEDS);
			else pouch.set(SEEDS, new Seeds(in.item(), in.count() - n));
			return new ItemStack(in.item(), n);
		}

		@Override
		public boolean overrideStackedOnOther(ItemStack self, Slot slot, ClickAction action, Player player) {
			if (action != ClickAction.SECONDARY || !Features.on("seed_pouch") || !slot.allowModification(player)) return false;
			if (slot.getItem().isEmpty()) {
				ItemStack out = extract(self, 64);
				if (out.isEmpty()) return false;
				ItemStack rest = slot.safeInsert(out);
				if (!rest.isEmpty()) insert(self, rest);
				return true;
			}
			return insert(self, slot.getItem());
		}

		@Override
		public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess carried) {
			if (action != ClickAction.SECONDARY || !Features.on("seed_pouch") || !slot.allowModification(player)) return false;
			if (!other.isEmpty()) return insert(self, other);
			ItemStack out = extract(self, 64);
			return !out.isEmpty() && carried.set(out);
		}

		@Override
		public InteractionResult useOn(UseOnContext c) {
			Player player = c.getPlayer();
			ItemStack pouch = c.getItemInHand();
			Seeds in = pouch.get(SEEDS);
			if (player == null || in == null || !Features.on("seed_pouch")) return InteractionResult.PASS;
			if (c.getLevel().isClientSide()) return InteractionResult.SUCCESS;
			int r = player.isSecondaryUseActive() ? 1 : 0;
			boolean any = false;
			for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
				if (!pouch.has(SEEDS)) break;
				BlockPos pos = c.getClickedPos().offset(x, 0, z);
				ItemStack one = extract(pouch, 1);
				if (one.useOn(new UseOnContext(c.getLevel(), player, c.getHand(), one, new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false))).consumesAction()) any = true;
				if (!one.isEmpty()) insert(pouch, one);
			}
			return any ? InteractionResult.CONSUME : InteractionResult.PASS;
		}

		@Override
		public boolean isBarVisible(ItemStack s) {
			return s.has(SEEDS);
		}

		@Override
		public int getBarWidth(ItemStack s) {
			Seeds in = s.get(SEEDS);
			return in == null ? 0 : Math.clamp(Math.round(13F * in.count() / Features.opt("seed_pouch", "max_items")), 1, 13);
		}

		@Override
		public int getBarColor(ItemStack s) {
			return 0x7FCF3F;
		}

		@Override
		public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
			Seeds in = s.get(SEEDS);
			if (in != null) out.add(Component.translatable("pseudoquark.pouch", new ItemStack(in.item()).getHoverName(), in.count(), Features.opt("seed_pouch", "max_items")).withStyle(ChatFormatting.GRAY));
		}

		@Override
		public boolean canFitInsideContainerItems() {
			return true;
		}
	}

	static class BottledCloud extends Item {
		BottledCloud(Properties p) {
			super(p);
		}

		private InteractionResult place(Level l, Player p, InteractionHand hand, BlockPos pos) {
			if (!Features.on("bottled_cloud") || !l.getBlockState(pos).canBeReplaced() || !l.getFluidState(pos).isEmpty() || !l.mayInteract(p, pos) || !p.mayBuild()) return InteractionResult.PASS;
			if (!l.isClientSide()) {
				l.setBlockAndUpdate(pos, Content.block("cloud").defaultBlockState());
				l.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1, 1);
				ItemStack s = p.getItemInHand(hand);
				p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, new ItemStack(Items.GLASS_BOTTLE)));
			}
			return InteractionResult.sidedSuccess(l.isClientSide());
		}

		@Override
		public InteractionResult useOn(UseOnContext c) {
			return c.getPlayer() == null ? InteractionResult.PASS : place(c.getLevel(), c.getPlayer(), c.getHand(), c.getClickedPos().relative(c.getClickedFace()));
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
			return result(l, p, hand, place(l, p, hand, BlockPos.containing(p.getEyePosition().add(p.getViewVector(1).scale(3)))));
		}
	}

	static class SlimeBucket extends Item {
		SlimeBucket(Properties p) {
			super(p);
		}

		@Override
		public void inventoryTick(ItemStack s, Level level, Entity owner, int slot, boolean held) {
			if (!(level instanceof ServerLevel l)) return;
			if (owner.tickCount % 20 != 0) return;
			ChunkPos c = owner.chunkPosition();
			boolean slime = l.dimension() == Level.OVERWORLD && WorldgenRandom.seedSlimeChunk(c.x, c.z, l.getSeed(), 987234911L).nextInt(10) == 0;
			if (slime && !s.has(EXCITED)) s.set(EXCITED, Unit.INSTANCE);
			else if (!slime) s.remove(EXCITED);
		}

		@Override
		public InteractionResult useOn(UseOnContext c) {
			Player p = c.getPlayer();
			if (p == null || !Features.on("slime_bucket")) return InteractionResult.PASS;
			if (c.getLevel() instanceof ServerLevel l) {
				var slime = EntityType.SLIME.create(l);
				if (slime == null) return InteractionResult.FAIL;
				slime.setSize(1, true);
				slime.setPersistenceRequired();
				BlockPos pos = c.getClickedPos().relative(c.getClickedFace());
				slime.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), 0);
				Component name = c.getItemInHand().get(DataComponents.CUSTOM_NAME);
				if (name != null) slime.setCustomName(name);
				if (!l.addFreshEntity(slime)) return InteractionResult.FAIL;
				l.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 1, 1);
				if (!p.hasInfiniteMaterials()) p.setItemInHand(c.getHand(), new ItemStack(Items.BUCKET));
			}
			return InteractionResult.sidedSuccess(c.getLevel().isClientSide());
		}
	}

	static class TorchArrowItem extends ArrowItem {
		TorchArrowItem(Properties p) {
			super(p);
			DispenserBlock.registerProjectileBehavior(this);
		}

		@Override
		public AbstractArrow createArrow(Level l, ItemStack s, LivingEntity owner, @Nullable ItemStack weapon) {
			return new TorchArrow(l, owner, s.copyWithCount(1), weapon);
		}

		@Override
		public Projectile asProjectile(Level l, Position pos, ItemStack s, Direction d) {
			TorchArrow a = new TorchArrow(l, pos.x(), pos.y(), pos.z(), s.copyWithCount(1));
			a.pickup = AbstractArrow.Pickup.ALLOWED;
			return a;
		}
	}

	static class Tome extends Item implements Hidden {
		Tome(Properties p) {
			super(p);
		}

		@Override
		public boolean isFoil(ItemStack s) {
			return true;
		}

		@Override
		public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
			Holder<Enchantment> e = s.get(TOME);
			if (e != null) out.add(Component.translatable("pseudoquark.tome.of", e.value().description()).withStyle(ChatFormatting.GRAY));
		}
	}

	static class PickarangItem extends Item {
		PickarangItem(Properties p) {
			super(p);
		}

		@Override
		public int getEnchantmentValue() {
			return 10;
		}

		@Override
		public boolean isValidRepairItem(ItemStack s, ItemStack with) {
			return with.is(Items.DIAMOND);
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
			return result(l, p, hand, fling(l, p, hand));
		}

		private InteractionResult fling(Level l, Player p, InteractionHand hand) {
			if (!Features.on("pickarang")) return InteractionResult.PASS;
			ItemStack s = p.getItemInHand(hand);
			if (l instanceof ServerLevel server) {
				Pickarang e = new Pickarang(l, p, s.copyWithCount(1));
				e.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.1F, 0);
				if (!server.addFreshEntity(e)) return InteractionResult.FAIL;
				if (!p.hasInfiniteMaterials()) p.setItemInHand(hand, ItemStack.EMPTY);
				else p.getCooldowns().addCooldown(this, 10);
			}
			p.playSound(SoundEvents.SNOWBALL_THROW, 0.5F, 0.6F);
			return InteractionResult.SUCCESS;
		}
	}

	static class FrameItem extends ItemFrameItem {
		private final boolean glowing;

		FrameItem(Properties p, boolean glowing) {
			super(EntityType.ITEM_FRAME, p);
			this.glowing = glowing;
		}

		@Override
		public InteractionResult useOn(UseOnContext c) {
			BlockPos pos = c.getClickedPos().relative(c.getClickedFace());
			Player player = c.getPlayer();
			Level l = c.getLevel();
			if (player == null || !player.mayUseItemAt(pos, c.getClickedFace(), c.getItemInHand()) || l.isOutsideBuildHeight(pos)) return InteractionResult.FAIL;
			GlassItemFrame f = new GlassItemFrame(l, pos, c.getClickedFace(), glowing);
			if (!f.survives()) return InteractionResult.CONSUME;
			if (!l.isClientSide()) {
				if (!l.addFreshEntity(f)) return InteractionResult.FAIL;
				f.playPlacementSound();
			}
			c.getItemInHand().consume(1, player);
			return InteractionResult.sidedSuccess(l.isClientSide());
		}
	}

	/** Samples biomes along an outward square spiral, a few per tick, and turns into a map on success. */
	public static class QuillItem extends Item implements Hidden {
		private static final int SPACING = 64;

		QuillItem(Properties p) {
			super(p);
		}

		static BlockPos spiral(BlockPos o, int n) {
			if (n == 0) return o;
			int ring = (int) Math.ceil((Math.sqrt(n + 1) - 1) / 2), side = ring * 2, k = n - (side - 1) * (side - 1), leg = k / side, i = k % side;
			int x = 0, z = 0;
			switch (leg) {
				case 0 -> { x = ring; z = -ring + 1 + i; }
				case 1 -> { x = ring - 1 - i; z = ring; }
				case 2 -> { x = -ring; z = ring - 1 - i; }
				default -> { x = -ring + 1 + i; z = -ring; }
			}
			return o.offset(x * SPACING, 0, z * SPACING);
		}

		public static Component biomeName(ResourceLocation biome) {
			return Component.translatable(net.minecraft.Util.makeDescriptionId("biome", biome));
		}

		@Override
		public void inventoryTick(ItemStack s, Level level, Entity owner, int slot, boolean held) {
			if (!(level instanceof ServerLevel l)) return;
			Quill q = s.get(QUILL);
			if (q == null || q.step() < 0 || !(owner instanceof ServerPlayer p) || l.dimension() != Level.OVERWORLD || !Features.on("pathfinder_maps")) return;
			BlockPos o = q.origin().orElse(p.blockPosition());
			int radius = Features.opt("pathfinder_maps", "radius") / SPACING, total = (2 * radius + 1) * (2 * radius + 1), step = q.step();
			int perTick = Math.max(1, total / Math.max(1, Features.opt("pathfinder_maps", "search_ticks")));
			ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, q.biome());
			for (int i = 0; i < perTick && step < total; i++, step++) {
				BlockPos at = spiral(o, step);
				if (!l.getUncachedNoiseBiome(at.getX() >> 2, 16, at.getZ() >> 2).is(key)) continue;
				ItemStack map = MapItem.create(l, at.getX(), at.getZ(), (byte) 2, true, true);
				MapItem.renderBiomePreviewMap(l, map);
				MapItemSavedData.addTargetDecoration(map, at, "+", MapDecorationTypes.RED_X);
				map.set(DataComponents.ITEM_NAME, Component.translatable("pseudoquark.quill.map", biomeName(q.biome())));
				Inventory inv = p.getInventory();
				for (int j = 0; j < inv.getContainerSize(); j++) if (inv.getItem(j) == s) {
					inv.setItem(j, map);
					p.playSound(SoundEvents.PLAYER_LEVELUP, 0.5F, 1.4F);
					return;
				}
				return;
			}
			if (step >= total) {
				p.displayClientMessage(Component.translatable("pseudoquark.quill.failed", biomeName(q.biome())), true);
				step = Features.opt("pathfinder_maps", "retry") != 0 ? 0 : -1;
				s.set(QUILL, new Quill(q.biome(), step == 0 ? Optional.empty() : Optional.of(o), step));
				return;
			}
			s.set(QUILL, new Quill(q.biome(), Optional.of(o), step));
		}

		@Override
		public Component getName(ItemStack s) {
			return super.getName(s);
		}
	}
}
