package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import io.github.pseudoquark.platform.Hooks;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;

public class TweakTests {
	private static Player player(GameTestHelper h, ItemStack held) {
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setPos(h.absoluteVec(new Vec3(1.5, 2, 1.5)));
		p.setItemInHand(InteractionHand.MAIN_HAND, held);
		return p;
	}

	private static InteractionResult click(GameTestHelper h, Player p, BlockPos rel, Direction face) {
		BlockPos at = h.absolutePos(rel);
		return Hooks.useBlock(p, h.getLevel(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), face, at, false));
	}

	private static InteractionResult click(GameTestHelper h, Player p, Entity e) {
		return Hooks.useEntity(p, h.getLevel(), InteractionHand.MAIN_HAND, e);
	}

	private static Holder<Enchantment> ench(GameTestHelper h, net.minecraft.resources.ResourceKey<Enchantment> k) {
		return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(k);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void harvestReplantsAndPaysOneSeed(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 2, 1);
		h.setBlock(pos.below(), Blocks.FARMLAND);
		h.setBlock(pos, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
		h.setBlock(3, 1, 3, Blocks.FARMLAND);
		h.setBlock(3, 2, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(5));
		Player p = player(h, ItemStack.EMPTY);
		h.assertTrue(click(h, p, pos, Direction.UP).consumesAction(), "ripe crop is harvested");
		h.assertBlockProperty(pos, CropBlock.AGE, 0);
		h.assertItemEntityPresent(Items.WHEAT);
		h.assertTrue(click(h, p, new BlockPos(3, 2, 3), Direction.UP) == InteractionResult.PASS, "unripe crop is left alone");
		h.assertBlockProperty(new BlockPos(3, 2, 3), CropBlock.AGE, 5);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void doubleDoorOpensTogether(GameTestHelper h) {
		for (int x = 1; x <= 2; x++) for (int y = 1; y <= 2; y++)
			h.setBlock(x, y, 1, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, x == 1 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT).setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
		h.useBlock(new BlockPos(1, 1, 1));
		h.runAfterDelay(2, () -> {
			for (int x = 1; x <= 2; x++) for (int y = 1; y <= 2; y++) h.assertBlockProperty(new BlockPos(x, y, 1), DoorBlock.OPEN, true);
			h.succeed();
		});
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void shulkerPackingKeepsItems(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, Blocks.CHEST);
		ChestBlockEntity chest = ((ChestBlockEntity) h.getBlockEntity(pos));
		chest.setItem(26, new ItemStack(Items.DIAMOND, 7));
		Player p = player(h, new ItemStack(Items.SHULKER_SHELL));
		p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHULKER_SHELL, 2));
		p.setShiftKeyDown(true);
		click(h, p, pos, Direction.UP);
		h.assertBlockPresent(Blocks.SHULKER_BOX, pos);
		h.assertTrue(((ShulkerBoxBlockEntity) h.getBlockEntity(pos)).getItem(26).getCount() == 7, "items kept");
		h.assertTrue(p.getMainHandItem().isEmpty() && p.getOffhandItem().getCount() == 1, "two shells used");
		h.assertItemEntityNotPresent(Items.DIAMOND);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void shulkerPackingRefusesNestedShulker(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, Blocks.CHEST);
		((ChestBlockEntity) h.getBlockEntity(pos)).setItem(0, new ItemStack(Items.SHULKER_BOX));
		Player p = player(h, new ItemStack(Items.SHULKER_SHELL));
		p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHULKER_SHELL));
		p.setShiftKeyDown(true);
		click(h, p, pos, Direction.UP);
		h.assertBlockPresent(Blocks.CHEST, pos);
		h.assertTrue(p.getMainHandItem().getCount() == 1, "shell kept");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void ladderExtendsDown(GameTestHelper h) {
		for (int y = 1; y <= 4; y++) h.setBlock(1, y, 2, Blocks.STONE);
		BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
		h.setBlock(1, 4, 1, ladder);
		Player p = player(h, new ItemStack(Items.LADDER, 2));
		click(h, p, new BlockPos(1, 4, 1), Direction.NORTH);
		h.assertBlockPresent(Blocks.LADDER, 1, 3, 1);
		h.assertTrue(p.getMainHandItem().getCount() == 1, "one ladder used");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void scaffoldingSubstitutionReachesTop(GameTestHelper h) {
		for (int y = 1; y <= 4; y++) h.setBlock(1, y, 1, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
		Player p = player(h, new ItemStack(Items.STONE, 2));
		p.setPos(h.absoluteVec(new Vec3(3.5, 1, 3.5)));
		click(h, p, new BlockPos(1, 1, 1), Direction.NORTH);
		h.assertBlockPresent(Blocks.STONE, 1, 5, 1);
		h.assertTrue(p.getMainHandItem().getCount() == 1, "one block used");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void magmaKeepsPowder(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.MAGMA_BLOCK);
		h.setBlock(1, 2, 1, Blocks.RED_CONCRETE_POWDER);
		h.setBlock(3, 1, 1, Blocks.STONE);
		h.setBlock(3, 2, 1, Blocks.RED_CONCRETE_POWDER);
		h.setBlock(1, 2, 2, Blocks.WATER);
		h.setBlock(3, 2, 2, Blocks.WATER);
		h.runAfterDelay(4, () -> {
			h.assertBlockPresent(Blocks.RED_CONCRETE_POWDER, 1, 2, 1);
			h.assertBlockPresent(Blocks.RED_CONCRETE, 3, 2, 1);
			h.succeed();
		});
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 200)
	public void coralLivesOnCactus(GameTestHelper h) {
		h.setBlock(1, 0, 1, Blocks.STONE);
		h.setBlock(1, 1, 1, Blocks.SAND);
		h.setBlock(1, 2, 1, Blocks.CACTUS);
		h.setBlock(1, 3, 1, Blocks.TUBE_CORAL_FAN.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
		h.setBlock(3, 1, 3, Blocks.STONE);
		h.setBlock(3, 2, 3, Blocks.TUBE_CORAL_FAN.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
		h.runAfterDelay(130, () -> {
			h.assertBlockPresent(Blocks.TUBE_CORAL_FAN, 1, 3, 1);
			h.assertBlockPresent(Blocks.DEAD_TUBE_CORAL_FAN, 3, 2, 3);
			h.succeed();
		});
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void fortunateGoldAddsLevels(GameTestHelper h) {
		var fortune = ench(h, Enchantments.FORTUNE);
		h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(fortune, new ItemStack(Items.GOLDEN_PICKAXE)) == 2, "golden pickaxe has fortune");
		h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(ench(h, Enchantments.LOOTING), new ItemStack(Items.GOLDEN_SWORD)) == 2, "golden sword has looting");
		ItemStack three = new ItemStack(Items.GOLDEN_PICKAXE);
		three.enchant(fortune, 3);
		h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(fortune, three) == 3, "a better real enchantment wins");
		h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(fortune, new ItemStack(Items.IRON_PICKAXE)) == 0, "other tools are untouched");
		h.assertTrue(!new ItemStack(Items.GOLDEN_PICKAXE).isEnchanted(), "nothing is written to the item");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void glassDropsShards(GameTestHelper h) {
		BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
		var l = h.getLevel();
		List<ItemStack> plain = Block.getDrops(Blocks.RED_STAINED_GLASS.defaultBlockState(), l, at, null, null, ItemStack.EMPTY);
		h.assertTrue(plain.size() == 1 && plain.getFirst().is(Content.item("red_shard")) && plain.getFirst().getCount() >= 2, "shards: " + plain);
		ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(ench(h, Enchantments.SILK_TOUCH), 1);
		List<ItemStack> whole = Block.getDrops(Blocks.GLASS.defaultBlockState(), l, at, null, null, silk);
		h.assertTrue(whole.size() == 1 && whole.getFirst().is(Items.GLASS), "silk touch: " + whole);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void chickenRidesHeadAndIsReleased(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.STONE);
		Chicken c = h.spawnWithNoFreeWill(EntityType.CHICKEN, 1, 2, 1);
		Player p = player(h, ItemStack.EMPTY);
		h.getLevel().addFreshEntity(p);
		click(h, p, c);
		h.assertTrue(TweakHooks.carried(p) == c, "chicken is carried");
		TweakHooks.release(p);
		h.assertTrue(!c.isPassenger() && c.isAlive(), "chicken is free again");
		p.discard();
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void poisonPotatoStopsGrowth(GameTestHelper h) {
		Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, 1, 2, 1);
		pig.setBaby(true);
		Player p = player(h, new ItemStack(Items.POISONOUS_POTATO, 64));
		for (int i = 0; i < 40 && !Boolean.TRUE.equals(PqAttachments.AGE_LOCKED.get(pig)); i++) click(h, p, pig);
		h.assertTrue(Boolean.TRUE.equals(PqAttachments.AGE_LOCKED.get(pig)) && pig.isBaby(), "piglet stays small");
		int left = p.getMainHandItem().getCount();
		click(h, p, pig);
		h.assertTrue(p.getMainHandItem().getCount() == left, "no more potatoes are taken");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void pigsHaveLitters(GameTestHelper h) {
		Pig a = h.spawnWithNoFreeWill(EntityType.PIG, 1, 2, 1), b = h.spawnWithNoFreeWill(EntityType.PIG, 2, 2, 1);
		int min = Features.opt("pig_litters", "min"), max = Features.opt("pig_litters", "max");
		a.spawnChildFromBreeding(h.getLevel(), b);
		int babies = (int) h.getEntities(EntityType.PIG).stream().filter(Pig::isBaby).count();
		h.assertTrue(babies >= min && babies <= max, "litter of " + babies);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 100)
	public void slimeOnMagmaSplitsIntoMagmaCubes(GameTestHelper h) {
		for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 1, z, Blocks.MAGMA_BLOCK);
		Slime s = h.spawnWithNoFreeWill(EntityType.SLIME, 2, 2, 2);
		s.setSize(2, true);
		h.runAfterDelay(5, () -> s.kill(h.getLevel()));
		h.succeedWhen(() -> {
			h.assertEntityPresent(EntityType.MAGMA_CUBE);
			h.assertEntityNotPresent(EntityType.SLIME);
		});
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void saferFalls(GameTestHelper h) {
		var rabbit = h.spawnWithNoFreeWill(EntityType.RABBIT, 1, 2, 1);
		var slime = h.spawnWithNoFreeWill(EntityType.SLIME, 3, 2, 3);
		slime.setSize(1, true);
		var src = h.getLevel().damageSources().fall();
		float full = rabbit.getMaxHealth();
		rabbit.causeFallDamage(6, 1, src);
		slime.causeFallDamage(40, 1, src);
		h.assertTrue(rabbit.getHealth() == full && slime.isAlive() && slime.getHealth() == slime.getMaxHealth(), "no damage");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void vexesDieWithEvoker(GameTestHelper h) {
		var evoker = h.spawnWithNoFreeWill(EntityType.EVOKER, 1, 2, 1);
		Vex mine = h.spawnWithNoFreeWill(EntityType.VEX, 2, 2, 2), wild = h.spawnWithNoFreeWill(EntityType.VEX, 3, 2, 3);
		mine.setOwner(evoker);
		evoker.kill(h.getLevel());
		h.assertTrue(!mine.isAlive() && wild.isAlive(), "only the summoned vex dies");
		wild.discard();
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void snowGolemDropsNamedHead(GameTestHelper h) {
		var golem = h.spawnWithNoFreeWill(EntityType.SNOW_GOLEM, 1, 2, 1);
		golem.setCustomName(net.minecraft.network.chat.Component.literal("Tester_1"));
		var witch = h.spawnWithNoFreeWill(EntityType.WITCH, 3, 2, 3);
		golem.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(witch), 1000);
		h.assertItemEntityPresent(Items.PLAYER_HEAD);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void petalsFloatOnlyOnWater(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.WATER);
		BlockState petals = Blocks.PINK_PETALS.defaultBlockState();
		h.assertTrue(petals.canSurvive(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1))), "on water");
		h.assertFalse(petals.canSurvive(h.getLevel(), h.absolutePos(new BlockPos(3, 3, 3))), "not in air");
		h.assertFalse(Blocks.POPPY.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1))), "other flowers sink");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void renamingCostsNoAnvilDurability(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, Blocks.ANVIL);
		Player p = player(h, ItemStack.EMPTY);
		p.giveExperienceLevels(300);
		for (int i = 0; i < 60; i++) {
			AnvilMenu m = new AnvilMenu(0, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(pos)));
			m.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
			m.setItemName("n" + i);
			m.getSlot(2).onTake(p, m.getSlot(2).getItem());
		}
		h.assertBlockPresent(Blocks.ANVIL, pos);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void tomeRaisesOnePastMaximum(GameTestHelper h) {
		var loot = ench(h, Enchantments.LOOTING);
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), tome = new ItemStack(Content.item("ancient_tome"));
		tome.set(PqItems.TOME, loot);
		h.assertTrue(ToolHooks.applyTome(sword, tome).isEmpty(), "needs the enchantment first");
		sword.enchant(loot, 3);
		ItemStack four = ToolHooks.applyTome(sword, tome);
		h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(loot, four) == 4, "looting IV");
		h.assertTrue(ToolHooks.applyTome(four, tome).isEmpty(), "no looting V");
		Player p = player(h, ItemStack.EMPTY);
		AnvilMenu m = new AnvilMenu(0, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))));
		m.getSlot(0).set(sword);
		m.getSlot(1).set(tome);
		h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(loot, m.getSlot(2).getItem()) == 4 && m.getCost() == Features.opt("ancient_tomes", "xp_cost"), "anvil offers it");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void beaconBeamTurns(GameTestHelper h) {
		BlockPos b = new BlockPos(1, 1, 1);
		h.setBlock(b, Blocks.BEACON);
		h.assertTrue(ToolHooks.trace(h.getLevel(), h.absolutePos(b)) == null, "straight beam is vanilla's");
		BlockState east = Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.EAST);
		h.setBlock(1, 3, 1, east);
		h.assertTrue(ToolHooks.trace(h.getLevel(), h.absolutePos(b)).isEmpty(), "sideways beam goes nowhere");
		h.setBlock(3, 3, 1, Content.block("red_corundum_cluster").defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
		h.setBlock(2, 3, 1, Blocks.RED_STAINED_GLASS);
		var beams = ToolHooks.trace(h.getLevel(), h.absolutePos(b));
		h.assertTrue(!beams.isEmpty() && beams.getLast().dir() == Direction.UP && beams.getLast().from().equals(h.absolutePos(new BlockPos(3, 3, 1))) && beams.getLast().strength() < 1, "beams " + beams);
		h.setBlock(3, 5, 1, Blocks.STONE);
		h.assertTrue(ToolHooks.trace(h.getLevel(), h.absolutePos(b)).isEmpty(), "blocked beam");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void pouchAbsorbsSameSeeds(GameTestHelper h) {
		ItemStack pouch = new ItemStack(Content.item("seed_pouch"));
		PqItems.SeedPouch.insert(pouch, new ItemStack(Items.WHEAT_SEEDS, 3));
		Player p = player(h, pouch);
		var drop = h.spawnItem(Items.WHEAT_SEEDS, 1, 2, 1);
		drop.setNoPickUpDelay();
		drop.playerTouch(p);
		var other = h.spawnItem(Items.CARROT, 1, 2, 1);
		other.setNoPickUpDelay();
		other.playerTouch(p);
		h.assertTrue(p.getMainHandItem().get(PqItems.SEEDS).count() == 4 && drop.isRemoved(), "seeds are in the pouch");
		h.assertTrue(p.getInventory().countItem(Items.CARROT) == 1 && p.getInventory().countItem(Items.WHEAT_SEEDS) == 0, "others go to the inventory");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void slimeBucketRoundTrip(GameTestHelper h) {
		Slime s = h.spawnWithNoFreeWill(EntityType.SLIME, 1, 2, 1);
		s.setSize(1, true);
		s.setCustomName(net.minecraft.network.chat.Component.literal("Gel"));
		Player p = player(h, new ItemStack(Items.BUCKET));
		click(h, p, s);
		h.assertTrue(p.getMainHandItem().is(Content.item("slime_bucket")) && s.isRemoved(), "caught");
		h.setBlock(1, 1, 1, Blocks.STONE);
		BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
		p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
		h.assertTrue(p.getMainHandItem().is(Items.BUCKET), "bucket returned");
		var out = h.getEntities(EntityType.SLIME);
		h.assertTrue(out.size() == 1 && out.getFirst().getSize() == 1 && out.getFirst().hasCustomName(), "one named slime");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void pikesScareOnlyInSight(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.OAK_FENCE);
		h.setBlock(1, 2, 1, Blocks.ZOMBIE_HEAD);
		Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 4, 1, 1);
		h.assertTrue(ToolHooks.nearest(z) != null, "seen");
		for (int y = 1; y <= 3; y++) for (int zz = 0; zz <= 2; zz++) h.setBlock(2, y, zz, Blocks.STONE);
		h.assertTrue(ToolHooks.nearest(z) == null, "hidden behind a wall");
		z.discard();
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void bannerTakesSixteenLayers(GameTestHelper h) {
		var patterns = h.getLevel().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
		var layer = new BannerPatternLayers.Layer(patterns.getOrThrow(BannerPatterns.STRIPE_TOP), DyeColor.RED);
		ItemStack banner = new ItemStack(Items.WHITE_BANNER);
		banner.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers(Collections.nCopies(10, layer)));
		Player p = player(h, ItemStack.EMPTY);
		LoomMenu m = new LoomMenu(0, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(BlockPos.ZERO)));
		m.getSlot(0).set(banner);
		m.getSlot(1).set(new ItemStack(Items.RED_DYE));
		h.assertTrue(!m.getSelectablePatterns().isEmpty() && m.clickMenuButton(p, 0) && !m.getSlot(3).getItem().isEmpty(), "eleventh layer");
		banner.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers(Collections.nCopies(16, layer)));
		m.getSlot(0).set(banner);
		h.assertTrue(m.getSlot(3).getItem().isEmpty(), "no seventeenth layer");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void quillTradesAreLoaded(GameTestHelper h) {
		// trades are code in this version: ask for what a cartographer of the second level can offer
		Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
		v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.CARTOGRAPHER).setLevel(2));
		boolean found = false;
		for (var t : Trades.join(v, new VillagerTrades.ItemListing[0])) {
			PqItems.Quill q = t.getOffer(v, h.getLevel().getRandom()).getResult().get(PqItems.QUILL);
			found |= q != null && q.toString().contains("minecraft:desert");
		}
		h.assertTrue(found, "trade is offered");
		h.succeed();
	}

	/** With hide_uncrafted on, a carried clock or compass counts as used and works again. */
	@GameTest(template = AllTests.EMPTY)
	public void carriedClocksAndCompassesWork(GameTestHelper h) {
		var options = Features.get("compasses_work_everywhere").options;
		int before = options.get("hide_uncrafted");
		try {
			for (int on = 0; on < 2; on++) {
				options.put("hide_uncrafted", on);
				for (Item i : List.of(Items.CLOCK, Items.COMPASS, Items.RECOVERY_COMPASS)) {
					ItemStack s = new ItemStack(i);
					Player p = player(h, s);
					s.inventoryTick(h.getLevel(), p, 0, true);
					h.assertTrue(s.has(PqItems.ACTIVATED) == (on == 1), i + " activated is wrong with hide_uncrafted=" + on);
				}
			}
		} finally {
			options.put("hide_uncrafted", before);
		}
		h.succeed();
	}

	/** Each dye must lead to the glint of its own colour. */
	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void runesKeepTheColourOfTheDye(GameTestHelper h) {
		for (DyeColor d : DyeColor.values()) {
			ItemStack dye = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getPath().equals(d.getSerializedName() + "_dye")).findFirst().orElseThrow());
			var in = new net.minecraft.world.item.crafting.SmithingRecipeInput(new ItemStack(Content.item("runic_template")), new ItemStack(Items.ENCHANTED_BOOK), dye);
			ItemStack out = h.getLevel().getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING, in, h.getLevel()).orElseThrow().value().assemble(in, h.getLevel().registryAccess());
			h.assertTrue(PqItems.glint(out.get(PqItems.RUNE)) == d, d + " dye glints as " + PqItems.glint(out.get(PqItems.RUNE)));
		}
		h.succeed();
	}
}
