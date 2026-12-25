package io.github.pseudoquark.hooks;

import io.github.pseudoquark.item.ItemData;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import io.github.pseudoquark.platform.Hooks;
import io.github.pseudoquark.*;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import java.util.function.ObjIntConsumer;
import net.minecraft.core.*;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;

/** Everything in the Tweaks category that can be done from events; the rest lives in mixins that call back here. */
public final class TweakHooks {
	private static final TagKey<Item> WIDE_HOES = TagKey.create(Registries.ITEM, PseudoQuark.id("wide_hoes"));
	private static final TagKey<Item> GOLD_TOOLS = TagKey.create(Registries.ITEM, PseudoQuark.id("fortunate_gold_tools"));
	private static final TagKey<Item> GOLD_WEAPONS = TagKey.create(Registries.ITEM, PseudoQuark.id("fortunate_gold_weapons"));
	private static final TagKey<Block> HOEABLE = TagKey.create(Registries.BLOCK, PseudoQuark.id("hoe_harvestable"));
	private static final TagKey<EntityType<?>> PETTABLE = TagKey.create(Registries.ENTITY_TYPE, PseudoQuark.id("pettable"));
	private static final ThreadLocal<Boolean> BREAKING = ThreadLocal.withInitial(() -> false);
	private TweakHooks() {}

	// ------------------------------------------------------------ small predicates used by mixins

	public static boolean onMagma(BlockGetter l, BlockPos pos) {
		return Features.on("magma_keeps_concrete_powder") && l.getBlockState(pos.below()).is(Blocks.MAGMA_BLOCK);
	}

	public static int bannerLayers() {
		return Features.on("more_banner_layers") ? Mth.clamp(Features.opt("more_banner_layers", "layers"), 6, 16) : 6;
	}

	/** The list of enchantments of a stack with the built-in ones of golden gear added. */
	public static ListTag builtIn(ItemStack stack, ListTag original) {
		if (!Features.on("fortunate_gold")) return original;
		boolean tool = stack.is(GOLD_TOOLS), weapon = stack.is(GOLD_WEAPONS);
		if (!tool && !weapon) return original;
		Map<Enchantment, Integer> all = EnchantmentHelper.deserializeEnchantments(original);
		if (tool) {
			// a real silk touch wins over the built-in fortune
			if (!all.containsKey(Enchantments.SILK_TOUCH)) add(all, "fortune", Enchantments.BLOCK_FORTUNE);
			add(all, "efficiency", Enchantments.BLOCK_EFFICIENCY);
			add(all, "silk_touch", Enchantments.SILK_TOUCH);
		} else {
			add(all, "looting", Enchantments.MOB_LOOTING);
			add(all, "sharpness", Enchantments.SHARPNESS);
		}
		add(all, "unbreaking", Enchantments.UNBREAKING);
		ListTag out = new ListTag();
		all.forEach((e, level) -> out.add(EnchantmentHelper.storeEnchantment(EnchantmentHelper.getEnchantmentId(e), level)));
		return out;
	}

	private static void add(Map<Enchantment, Integer> all, String option, Enchantment e) {
		int level = Features.opt("fortunate_gold", option);
		if (level > 0) all.merge(e, level, Math::max);
	}

	// ------------------------------------------------------------ player movement, runs on both sides

	public static void playerTick(Player p) {
		if (p.isSpectator()) return;
		if (p.isFallFlying() && p.isLocalPlayer() && Features.on("campfires_boost_elytra")) campfireBoost(p);
		if (Features.on("enhanced_ladders") && p.isLocalPlayer() && p.onClimbable() && !p.onGround() && p.getXRot() > 70 && p.zza == 0 && p.xxa == 0 && !p.isShiftKeyDown() && !p.jumping && p.getFeetBlockState().getBlock() instanceof LadderBlock) {
			Vec3 v = p.getDeltaMovement();
			p.move(MoverType.SELF, new Vec3(0, -Features.opt("enhanced_ladders", "slide_speed") / 100.0, 0));
			p.setDeltaMovement(v.x, Math.min(v.y, 0), v.z);
			p.resetFallDistance();
		}
		if (carried(p) != null) {
			Vec3 v = p.getDeltaMovement();
			if (!p.onGround() && v.y < 0 && !p.isFallFlying() && !p.getAbilities().flying) p.setDeltaMovement(v.x, v.y * 0.6, v.z);
			p.resetFallDistance();
		}
	}

	private static void campfireBoost(Player p) {
		BlockPos.MutableBlockPos pos = p.blockPosition().mutable();
		for (int i = 0; i < Features.opt("campfires_boost_elytra", "range"); i++, pos.move(Direction.DOWN)) {
			BlockState s = p.level().getBlockState(pos);
			if (s.isAir() || s.getBlock() instanceof io.github.pseudoquark.block.SimpleBlocks.Grate) continue;
			if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT) && s.getValue(CampfireBlock.SIGNAL_FIRE)) {
				double force = Features.opt("campfires_boost_elytra", "strength") / 400.0;
				Vec3 v = p.getDeltaMovement();
				p.setDeltaMovement(v.x, s.is(Blocks.SOUL_CAMPFIRE) ? Math.max(v.y - force, -1.5) : Math.min(v.y + force, 1.0), v.z);
				return;
			}
			if (!s.getCollisionShape(p.level(), pos).isEmpty()) return;
		}
	}

	/** Lets a rocket start the glide, from the ground as well. */
	public static boolean launch(Player p) {
		if (!Features.on("better_elytra_rockets") || p.isFallFlying() || p.isPassenger() || p.isInWater() || p.isInLava() || p.getAbilities().flying || p.hasEffect(MobEffects.LEVITATION)) return false;
		ItemStack wings = p.getItemBySlot(EquipmentSlot.CHEST);
		if (!wings.is(Items.ELYTRA) || !ElytraItem.isFlyEnabled(wings)) return false;
		if (p.onGround()) {
			p.push(0, 0.6, 0);
			p.setOnGround(false);
		}
		p.startFallFlying();
		return true;
	}

	// ------------------------------------------------------------ chickens on heads

	public static Chicken carried(Player p) {
		return p.getFirstPassenger() instanceof Chicken c ? c : null;
	}

	public static void release(Player p) {
		Chicken c = carried(p);
		if (c == null) return;
		c.stopRiding();
		syncPassengers(p);
	}

	private static void syncPassengers(Player p) {
		if (p instanceof ServerPlayer sp) sp.connection.send(new ClientboundSetPassengersPacket(sp));
	}

	// ------------------------------------------------------------ interactions

	private static InteractionResult onEntity(Player p, Level l, InteractionHand hand, Entity e) {
		ItemStack s = p.getItemInHand(hand);
		if (p.isSpectator()) return InteractionResult.PASS;
		boolean server = !l.isClientSide();
		if (e instanceof Chicken c && s.isEmpty() && hand == InteractionHand.MAIN_HAND && !p.isShiftKeyDown() && !c.isPassenger() && !c.isVehicle() && p.getPassengers().isEmpty() && Features.on("grab_chickens")) {
			if (server) {
				if (!c.startRiding(p, true)) return InteractionResult.FAIL;
				syncPassengers(p);
			}
			return InteractionResult.SUCCESS;
		}
		if (s.isEmpty() && p.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND && e instanceof LivingEntity pet && Features.on("pat_the_dogs") && (e.getType().is(PETTABLE) || e instanceof Cat && Features.opt("pat_the_dogs", "cats") != 0)) {
			if (server) {
				((ServerLevel) l).sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), 1, 0.2, 0.1, 0.2, 0);
				if (e instanceof Mob m) m.playAmbientSound();
				pet.gameEvent(GameEvent.ENTITY_INTERACT, p);
			}
			return InteractionResult.SUCCESS;
		}
		if (s.is(Items.POISONOUS_POTATO) && e instanceof Animal a && a.isBaby() && !PqAttachments.AGE_LOCKED.get(a, false) && Features.on("poison_potato_usage")) {
			if (server) {
				ItemData.consume(s, 1, p);
				a.playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.2F);
				if (l.getRandom().nextInt(100) < Features.opt("poison_potato_usage", "chance")) {
					a.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
					PqAttachments.AGE_LOCKED.set(a, true);
					a.setPersistenceRequired();
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (e instanceof Pig pig && s.is(Items.GOLDEN_CARROT) && !pig.isBaby() && pig.getAge() == 0 && pig.canFallInLove() && Features.on("pig_litters") && server) PqAttachments.GOLDEN_FED.set(pig, true);
		if (e instanceof ItemFrame frame && p.isShiftKeyDown() && s.getItem() instanceof DyeItem dye && Features.on("dyeable_item_frames")) {
			if (server) {
				Integer old = PqAttachments.FRAME_COLOR.get(frame);
				PqAttachments.FRAME_COLOR.set(frame, PqItems.dye(old, List.of(dye.getDyeColor())));
				ItemData.consume(s, 1, p);
				l.playSound(null, e, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult onBlock(Player p, Level l, InteractionHand hand, BlockHitResult hit) {
		if (p.isSpectator()) return InteractionResult.PASS;
		ItemStack s = p.getItemInHand(hand);
		BlockPos pos = hit.getBlockPos();
		BlockState b = l.getBlockState(pos);
		boolean may = p.mayBuild() && l.mayInteract(p, pos), server = !l.isClientSide();
		if (s.isEmpty() && hand == InteractionHand.MAIN_HAND && carried(p) != null) {
			release(p);
			return InteractionResult.SUCCESS;
		}
		if (!may) return InteractionResult.PASS;
		if (hand == InteractionHand.MAIN_HAND && !p.isShiftKeyDown() && Features.on("simple_harvest")) {
			InteractionResult r = harvest(p, l, pos, b, s);
			if (r != InteractionResult.PASS) return r;
		}
		if (s.is(Items.BONE_MEAL) && b.is(Blocks.SPORE_BLOSSOM) && Features.on("renewable_spores")) {
			if (l instanceof ServerLevel sl) {
				ItemData.consume(s, 1, p);
				l.levelEvent(1505, pos, 15);
				if (l.getRandom().nextInt(100) < Features.opt("renewable_spores", "chance")) Block.popResource(sl, pos, new ItemStack(Items.SPORE_BLOSSOM));
			}
			return InteractionResult.SUCCESS;
		}
		if (p.isShiftKeyDown() && p.getMainHandItem().is(Items.SHULKER_SHELL) && p.getOffhandItem().is(Items.SHULKER_SHELL) && b.getBlock() instanceof ChestBlock && l.getBlockEntity(pos) instanceof ChestBlockEntity chest && Features.on("shulker_packing")) {
			if (server) pack(p, l, pos, b, chest);
			return InteractionResult.SUCCESS;
		}
		if (s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof LadderBlock && b.getBlock() instanceof LadderBlock && !p.isShiftKeyDown() && Features.on("enhanced_ladders")) return extendLadder(p, l, s, bi, pos);
		if (s.getItem() instanceof BlockItem bi && b.is(Blocks.SCAFFOLDING) && !s.is(Items.SCAFFOLDING) && !p.isShiftKeyDown() && Features.on("scaffolding_substitution")) return substitute(p, l, hand, s, bi, pos, hit);
		// in shallow water the click goes through to the floor, but petals belong on the surface
		return petals(s) ? onWater(p, l, hand) : InteractionResult.PASS;
	}

	private static InteractionResult extendLadder(Player p, Level l, ItemStack s, BlockItem ladder, BlockPos pos) {
		BlockState top = l.getBlockState(pos);
		BlockPos.MutableBlockPos at = pos.mutable();
		while (l.getBlockState(at).getBlock() instanceof LadderBlock) at.move(Direction.DOWN);
		BlockState old = l.getBlockState(at);
		if (l.isOutsideBuildHeight(at) || !old.canBeReplaced() || !old.getFluidState().isEmpty() && !old.getFluidState().isSourceOfType(Fluids.WATER)) return InteractionResult.PASS;
		BlockState place = ladder.getBlock().defaultBlockState().setValue(LadderBlock.FACING, top.getValue(LadderBlock.FACING)).setValue(LadderBlock.WATERLOGGED, old.getFluidState().isSourceOfType(Fluids.WATER));
		if (!place.canSurvive(l, at)) return InteractionResult.PASS;
		if (!l.isClientSide()) {
			l.setBlockAndUpdate(at, place);
			l.playSound(null, at, place.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, 0.8F);
			l.gameEvent(p, GameEvent.BLOCK_PLACE, at);
			ItemData.consume(s, 1, p);
		}
		return InteractionResult.SUCCESS;
	}

	/** Follows the scaffolding upwards (or sideways when its top is clicked) and places at the far end. */
	private static InteractionResult substitute(Player p, Level l, InteractionHand hand, ItemStack s, BlockItem item, BlockPos pos, BlockHitResult hit) {
		Direction d = hit.getDirection() == Direction.UP ? p.getDirection() : Direction.UP;
		BlockPos.MutableBlockPos at = pos.mutable();
		int bounces = Features.opt("scaffolding_substitution", "max_bounces");
		for (int i = 0; i < 512; i++) {
			at.move(d);
			if (l.isOutsideBuildHeight(at)) return InteractionResult.PASS;
			BlockState b = l.getBlockState(at);
			if (b.is(Blocks.SCAFFOLDING)) continue;
			BlockPlaceContext c = new BlockPlaceContext(p, hand, s, new BlockHitResult(Vec3.atCenterOf(at), d.getOpposite(), at.immutable(), false));
			if (b.canBeReplaced(c)) return item.place(c);
			if (bounces-- <= 0) return InteractionResult.PASS;
			at.move(d.getOpposite());
			d = d.getAxis().isVertical() ? p.getDirection() : Direction.UP;
		}
		return InteractionResult.PASS;
	}

	private static void pack(Player p, Level l, BlockPos pos, BlockState b, ChestBlockEntity chest) {
		chest.unpackLootTable(p);
		List<ItemStack> items = new ArrayList<>();
		for (int i = 0; i < chest.getContainerSize(); i++) items.add(chest.getItem(i).copy());
		for (ItemStack s : items) if (!s.isEmpty() && !s.getItem().canFitInsideContainerItems()) return;
		chest.clearContent();
		Component name = chest.getCustomName();
		ItemData.consume(p.getMainHandItem(), 1, p);
		ItemData.consume(p.getOffhandItem(), 1, p);
		l.setBlockAndUpdate(pos, Blocks.SHULKER_BOX.defaultBlockState());
		if (l.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity box) {
			for (int i = 0; i < items.size(); i++) box.setItem(i, items.get(i));
			if (name != null) box.setCustomName(name);
			box.setChanged();
		}
		l.playSound(null, pos, SoundEvents.SHULKER_BOX_CLOSE, SoundSource.BLOCKS, 1, 1);
	}

	// ------------------------------------------------------------ harvesting

	private static IntegerProperty age(Block b) {
		return b instanceof NetherWartBlock ? NetherWartBlock.AGE : b instanceof CocoaBlock ? CocoaBlock.AGE : null;
	}

	/** State of a freshly replanted crop, or null when the block is not a ripe crop. */
	private static BlockState replanted(BlockState b) {
		if (b.getBlock() instanceof CropBlock c) return c.isMaxAge(b) ? c.getStateForAge(0) : null;
		IntegerProperty age = age(b.getBlock());
		if (age == null) return null;
		return b.getValue(age) == Collections.max(age.getPossibleValues()) ? b.setValue(age, 0) : null;
	}

	private static InteractionResult harvest(Player p, Level l, BlockPos pos, BlockState b, ItemStack tool) {
		if (replanted(b) == null || tool.is(Items.BONE_MEAL)) return InteractionResult.PASS;
		if (!(l instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
		boolean hoe = tool.is(ItemTags.HOES), wide = hoe && Features.opt("simple_harvest", "hoe_area") != 0;
		int r = wide ? Features.opt("simple_harvest", "hoe_radius") : 0;
		for (BlockPos at : BlockPos.betweenClosed(pos.offset(-r, 0, -r), pos.offset(r, 0, r))) {
			BlockState s = l.getBlockState(at), next = replanted(s);
			if (next == null || !l.mayInteract(p, at)) continue;
			boolean paid = false;
			Item seed = s.getBlock().asItem();
			for (ItemStack drop : Block.getDrops(s, sl, at, null, p, tool)) {
				if (!paid && drop.is(seed)) {
					drop.shrink(1);
					paid = true;
				}
				if (!drop.isEmpty()) Block.popResource(l, at, drop);
			}
			l.levelEvent(2001, at, Block.getId(s));
			l.setBlock(at, next, 2);
			l.gameEvent(p, GameEvent.BLOCK_CHANGE, at);
			if (hoe) ItemData.hurt(tool, 1, p, InteractionHand.MAIN_HAND);
		}
		p.causeFoodExhaustion(0.005F);
		return InteractionResult.SUCCESS;
	}

	private static boolean hoeable(BlockState s) {
		return s.is(HOEABLE) || replanted(s) != null;
	}

	private static void hoeBreak(ServerLevel l, ServerPlayer p, BlockPos pos, BlockState broken) {
		ItemStack hoe = p.getMainHandItem();
		if (BREAKING.get() || !hoe.is(ItemTags.HOES) || !hoeable(broken) || !Features.on("hoe_harvesting")) return;
		int r = hoe.is(WIDE_HOES) ? 2 : 1;
		BREAKING.set(true);
		try {
			for (BlockPos at : BlockPos.betweenClosed(pos.offset(-r, 0, -r), pos.offset(r, 0, r))) {
				if (at.equals(pos) || !hoeable(l.getBlockState(at)) || !p.getMainHandItem().is(ItemTags.HOES)) continue;
				p.gameMode.destroyBlock(at.immutable());
				ItemData.hurt(p.getMainHandItem(), 1, p, InteractionHand.MAIN_HAND);
			}
		} finally {
			BREAKING.set(false);
		}
	}

	// ------------------------------------------------------------ water placement

	private static boolean petals(ItemStack s) {
		return s.getItem() instanceof BlockItem b && b.getBlock() instanceof PinkPetalsBlock && Features.on("petals_on_water");
	}

	/** A ridden horse paddles, so that its back stays above the water. */
	public static void swim(LivingEntity e) {
		if (!(e instanceof net.minecraft.world.entity.animal.horse.AbstractHorse) || e instanceof net.minecraft.world.entity.animal.horse.SkeletonHorse || !(e.getControllingPassenger() instanceof Player)) return;
		if (e.isInWater() && e.getFluidHeight(FluidTags.WATER) > 0.9 && Features.on("swimming_horses")) e.setDeltaMovement(e.getDeltaMovement().add(0, 0.04, 0));
	}

	private static InteractionResult onWater(Player p, Level l, InteractionHand hand) {
		ItemStack s = p.getItemInHand(hand);
		boolean petals = petals(s), sponge = s.is(Items.SPONGE) && Features.on("sponges_on_water");
		if (!petals && !sponge) return InteractionResult.PASS;
		Vec3 from = p.getEyePosition(), to = from.add(p.getViewVector(1).scale(ItemData.reach(p)));
		BlockHitResult hit = l.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, p));
		BlockPos up = hit.getBlockPos().above();
		if (hit.getType() != HitResult.Type.BLOCK || !l.getFluidState(hit.getBlockPos()).isSourceOfType(Fluids.WATER) || !l.getFluidState(up).isEmpty()) return InteractionResult.PASS;
		BlockPlaceContext c = new BlockPlaceContext(p, hand, s, new BlockHitResult(Vec3.atBottomCenterOf(up), Direction.UP, up, false));
		// between the petals of a full patch nothing may slip through to the floor
		if (!l.getBlockState(up).canBeReplaced(c)) return petals && l.getBlockState(up).is(((BlockItem) s.getItem()).getBlock()) ? InteractionResult.FAIL : InteractionResult.PASS;
		return ((BlockItem) s.getItem()).place(c);
	}

	public static boolean floats(Block self, BlockGetter l, BlockPos below) {
		return self instanceof PinkPetalsBlock && Features.on("petals_on_water") && l.getFluidState(below).isSourceOfType(Fluids.WATER) && l.getFluidState(below.above()).isEmpty();
	}

	// ------------------------------------------------------------ doors

	/** Moves the other half of a double door along. */
	public static void openPartner(Level l, BlockPos pos, BlockState after) {
		if (!Features.on("double_door_opening") || !after.hasProperty(DoorBlock.HINGE)) return;
		Direction f = after.getValue(DoorBlock.FACING);
		boolean left = after.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT;
		BlockPos at = pos.relative(left ? f.getClockWise() : f.getCounterClockWise());
		BlockState s = l.getBlockState(at);
		if (s.getBlock() instanceof DoorBlock d && d.type().canOpenByHand() && s.getValue(DoorBlock.FACING) == f && s.getValue(DoorBlock.HINGE) != after.getValue(DoorBlock.HINGE)
			&& s.getValue(DoorBlock.HALF) == after.getValue(DoorBlock.HALF) && !s.getValue(DoorBlock.OPEN).equals(after.getValue(DoorBlock.OPEN))) l.setBlock(at, s.setValue(DoorBlock.OPEN, after.getValue(DoorBlock.OPEN)), 10);
	}

	// ------------------------------------------------------------ deaths

	private static void onDeath(LivingEntity e, net.minecraft.world.damagesource.DamageSource source) {
		if (!(e.level() instanceof ServerLevel l)) return;
		if (e instanceof Player p) release(p);
		if (e instanceof Evoker && Features.on("vexes_die_with_masters"))
			for (Vex v : l.getEntitiesOfClass(Vex.class, e.getBoundingBox().inflate(64), v -> v.isAlive() && v.getOwner() == e)) v.kill();
		if (e instanceof SnowGolem g && g.hasPumpkin() && g.hasCustomName() && source.getEntity() instanceof Witch && Features.on("snow_golem_player_heads")) {
			String name = g.getCustomName().getString();
			if (name.matches("[A-Za-z0-9_]{1,16}")) {
				ItemStack head = new ItemStack(Items.PLAYER_HEAD);
				head.getOrCreateTag().putString("SkullOwner", name);
				g.spawnAtLocation(head);
			}
		}
		if (e instanceof EnderDragon && Features.on("dragon_scales") && l.getDragonFight() != null && l.getDragonFight().hasPreviouslyKilledDragon()) {
			// dropped beside the nearest player: the dragon itself dies above the exit portal
			Player near = l.getNearestPlayer(e, 256);
			Vec3 at = near != null ? near.position() : Vec3.atBottomCenterOf(l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, e.blockPosition()));
			ItemEntity drop = new ItemEntity(l, at.x, at.y + 0.5, at.z, new ItemStack(Content.item("dragon_scale")));
			drop.setExtendedLifetime();
			drop.setGlowingTag(true);
			l.addFreshEntity(drop);
		}
	}

	// ------------------------------------------------------------ breeding

	public static void extraPiglets(ServerLevel l, Animal a, Animal partner) {
		boolean golden = PqAttachments.GOLDEN_FED.get(a, false) | PqAttachments.GOLDEN_FED.get(partner, false);
		PqAttachments.GOLDEN_FED.set(a, null);
		PqAttachments.GOLDEN_FED.set(partner, null);
		if (!(a instanceof Pig) || !Features.on("pig_litters")) return;
		int min = Features.opt("pig_litters", "min"), max = Math.max(min, Features.opt("pig_litters", golden ? "golden_max" : "max"));
		for (int n = min + l.getRandom().nextInt(max - min + 1); n > 1; n--) {
			AgeableMob child = a.getBreedOffspring(l, partner);
			if (child == null) return;
			child.setBaby(true);
			child.moveTo(a.getX(), a.getY(), a.getZ(), 0, 0);
			l.addFreshEntityWithPassengers(child);
		}
	}

	// ------------------------------------------------------------ compasses

	public static void compassTick(ItemStack s, ServerLevel l, Entity owner) {
		boolean on = Features.on("compasses_work_everywhere");
		if (on && Features.opt("compasses_work_everywhere", "hide_uncrafted") != 0 && !PqItems.ACTIVATED.on(s)) PqItems.ACTIVATED.set(s, ItemData.Unit.INSTANCE);
		if (!s.is(Items.COMPASS)) return;
		GlobalPos to = null;
		if (on && !CompassItem.isLodestoneCompass(s) && owner instanceof Player p) {
			if (l.dimension() == Level.END) to = GlobalPos.of(Level.END, BlockPos.ZERO);
			else if (l.dimension() == Level.NETHER) to = PqAttachments.NETHER_PORTAL.get(p);
		}
		if (!Objects.equals(to, PqItems.COMPASS_TARGET.get(s))) {
			if (to == null) PqItems.COMPASS_TARGET.remove(s);
			else PqItems.COMPASS_TARGET.set(s, to);
		}
	}

	// ------------------------------------------------------------ registration

	private static void unlockRecipes(ServerPlayer p) {
		if (!Features.on("automatic_recipe_unlock")) return;
		boolean any = false;
		for (var r : p.level().getServer().getRecipeManager().getRecipes()) {
			if (r.isSpecial() || p.getRecipeBook().contains(r)) continue;
			p.getRecipeBook().add(r);
			any = true;
		}
		if (any) p.getRecipeBook().sendInitialRecipeBook(p);
	}

	public static void init() {
		Hooks.USE_ENTITY.add(TweakHooks::onEntity);
		Hooks.USE_BLOCK.add(TweakHooks::onBlock);
		Hooks.USE_ITEM.add(TweakHooks::onWater);
		Hooks.AFTER_BREAK.add((l, p, pos, state) -> {
			if (l instanceof ServerLevel sl && p instanceof ServerPlayer sp) hoeBreak(sl, sp, pos, state);
		});
		Hooks.DEATH.add(TweakHooks::onDeath);
		Hooks.JOIN.add(TweakHooks::unlockRecipes);
		Hooks.LEAVE.add(TweakHooks::release);
		Hooks.CHANGED_LEVEL.add((p, to) -> {
			if (to.dimension() == Level.NETHER) PqAttachments.NETHER_PORTAL.set(p, GlobalPos.of(Level.NETHER, p.blockPosition()));
		});
		Hooks.SERVER_STARTING.add(s -> refresh());
		Hooks.LEVEL_TICK.add(l -> {
			if (l.getGameTime() % 10 != 0 || !Features.on("villagers_follow_emeralds")) return;
			for (ServerPlayer p : l.players()) {
				if (p.isSpectator() || !p.getMainHandItem().is(Items.EMERALD_BLOCK) && !p.getOffhandItem().is(Items.EMERALD_BLOCK)) continue;
				for (Villager v : l.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(10), v -> !v.isSleeping() && !v.isTrading() && v.hasLineOfSight(p))) {
					v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(p, true));
					if (v.distanceToSqr(p) > 6) v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(p, 0.6F, 2));
				}
			}
		});
		CauldronInteraction.WATER.put(Items.FILLED_MAP, (state, level, pos, player, hand, stack) -> {
			if (!Features.on("map_washing")) return InteractionResult.PASS;
			if (!level.isClientSide()) {
				player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.MAP), false));
				LayeredCauldronBlock.lowerFillLevel(state, level, pos);
				level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.4F);
			}
			return InteractionResult.sidedSuccess(level.isClientSide());
		});
	}

	/** Burn times of our own items and of torches. The game builds its fuel table anew for every question. */
	private static final Map<Item, Integer> FUELS = new HashMap<>();

	public static void fuels(ObjIntConsumer<Item> out) {
		if (FUELS.isEmpty()) for (Content.Entry e : Content.ENTRIES.values()) if (e.json().has("fuel")) FUELS.put(e.item(), e.json().get("fuel").getAsInt());
		FUELS.forEach(out::accept);
		if (Features.on("utility_recipes") && Features.opt("utility_recipes", "torch_fuel") != 0) for (Item i : List.of(Items.TORCH, Items.SOUL_TORCH)) out.accept(i, 400);
	}

	/** Whenever our settings may have changed: when a world loads and on /reload. */
	public static void refresh() {
		compost();
	}

	public static final List<Item> ROTTEN = List.of(Items.ROTTEN_FLESH, Items.POISONOUS_POTATO);

	public static boolean compostRotten() {
		return Features.on("utility_recipes") && Features.opt("utility_recipes", "compost_rotten") != 0;
	}

	/** Rotten food composts like seeds do; set together with the burn times. */
	private static void compost() {
		boolean on = compostRotten();
		for (Item i : ROTTEN) {
			if (on) ComposterBlock.COMPOSTABLES.put(i, 0.3F);
			else ComposterBlock.COMPOSTABLES.removeFloat(i);
		}
	}
}
