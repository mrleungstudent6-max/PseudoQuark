package io.github.pseudoquark.test;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.damagesource.DamageSource;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import io.github.pseudoquark.platform.Hooks;
import net.minecraft.core.*;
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
		Player p = Kit.survivor(h);
		Kit.move(p, h.absoluteVec(new Vec3(1.5, 2, 1.5)));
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

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void harvestReplantsAndPaysOneSeed(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 2, 1);
		h.setBlock(pos.below(), Blocks.FARMLAND);
		h.setBlock(pos, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
		h.setBlock(3, 1, 3, Blocks.FARMLAND);
		h.setBlock(3, 2, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(5));
		Player p = player(h, ItemStack.EMPTY);
		Kit.assertTrue(h, click(h, p, pos, Direction.UP).consumesAction(), "ripe crop is harvested");
		h.assertBlockProperty(pos, CropBlock.AGE, 0);
		Kit.assertItem(h, Items.WHEAT);
		Kit.assertTrue(h, click(h, p, new BlockPos(3, 2, 3), Direction.UP) == InteractionResult.PASS, "unripe crop is left alone");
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
		Kit.assertTrue(h, ((ShulkerBoxBlockEntity) h.getBlockEntity(pos)).getItem(26).getCount() == 7, "items kept");
		Kit.assertTrue(h, p.getMainHandItem().isEmpty() && p.getOffhandItem().getCount() == 1, "two shells used");
		Kit.assertNoItem(h, Items.DIAMOND);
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
		Kit.assertTrue(h, p.getMainHandItem().getCount() == 1, "shell kept");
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
		Kit.assertTrue(h, p.getMainHandItem().getCount() == 1, "one ladder used");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void scaffoldingSubstitutionReachesTop(GameTestHelper h) {
		for (int y = 1; y <= 4; y++) h.setBlock(1, y, 1, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
		Player p = player(h, new ItemStack(Items.STONE, 2));
		Kit.move(p, h.absoluteVec(new Vec3(3.5, 1, 3.5)));
		click(h, p, new BlockPos(1, 1, 1), Direction.NORTH);
		h.assertBlockPresent(Blocks.STONE, 1, 5, 1);
		Kit.assertTrue(h, p.getMainHandItem().getCount() == 1, "one block used");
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
		var fortune = Enchantments.BLOCK_FORTUNE;
		Kit.assertTrue(h, EnchantmentHelper.getItemEnchantmentLevel(fortune, new ItemStack(Items.GOLDEN_PICKAXE)) == 2, "golden pickaxe has fortune");
		Kit.assertTrue(h, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MOB_LOOTING, new ItemStack(Items.GOLDEN_SWORD)) == 2, "golden sword has looting");
		ItemStack three = new ItemStack(Items.GOLDEN_PICKAXE);
		three.enchant(fortune, 3);
		Kit.assertTrue(h, EnchantmentHelper.getItemEnchantmentLevel(fortune, three) == 3, "a better real enchantment wins");
		Kit.assertTrue(h, EnchantmentHelper.getItemEnchantmentLevel(fortune, new ItemStack(Items.IRON_PICKAXE)) == 0, "other tools are untouched");
		Kit.assertTrue(h, !new ItemStack(Items.GOLDEN_PICKAXE).isEnchanted(), "nothing is written to the item");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void glassDropsShards(GameTestHelper h) {
		BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
		var l = h.getLevel();
		List<ItemStack> plain = Block.getDrops(Blocks.RED_STAINED_GLASS.defaultBlockState(), l, at, null, null, ItemStack.EMPTY);
		Kit.assertTrue(h, plain.size() == 1 && plain.get(0).getItem() == Content.item("red_shard") && plain.get(0).getCount() >= 2, "shards: " + plain);
		ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		List<ItemStack> whole = Block.getDrops(Blocks.GLASS.defaultBlockState(), l, at, null, null, silk);
		Kit.assertTrue(h, whole.size() == 1 && whole.get(0).getItem() == Items.GLASS, "silk touch: " + whole);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void chickenRidesHeadAndIsReleased(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.STONE);
		Chicken c = h.spawnWithNoFreeWill(EntityType.CHICKEN, 1, 2, 1);
		Player p = player(h, ItemStack.EMPTY);
		h.getLevel().addFreshEntity(p);
		click(h, p, c);
		Kit.assertTrue(h, TweakHooks.carried(p) == c, "chicken is carried");
		TweakHooks.release(p);
		Kit.assertTrue(h, !c.isPassenger() && c.isAlive(), "chicken is free again");
		p.remove();
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void poisonPotatoStopsGrowth(GameTestHelper h) {
		Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, 1, 2, 1);
		pig.setBaby(true);
		Player p = player(h, new ItemStack(Items.POISONOUS_POTATO, 64));
		for (int i = 0; i < 40 && !Boolean.TRUE.equals(PqAttachments.AGE_LOCKED.get(pig)); i++) click(h, p, pig);
		Kit.assertTrue(h, Boolean.TRUE.equals(PqAttachments.AGE_LOCKED.get(pig)) && pig.isBaby(), "piglet stays small");
		int left = p.getMainHandItem().getCount();
		click(h, p, pig);
		Kit.assertTrue(h, p.getMainHandItem().getCount() == left, "no more potatoes are taken");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void pigsHaveLitters(GameTestHelper h) {
		Pig a = h.spawnWithNoFreeWill(EntityType.PIG, 1, 2, 1), b = h.spawnWithNoFreeWill(EntityType.PIG, 2, 2, 1);
		int min = Features.opt("pig_litters", "min"), max = Features.opt("pig_litters", "max");
		a.spawnChildFromBreeding(h.getLevel(), b);
		int babies = (int) Kit.entities(h, EntityType.PIG).stream().filter(Pig::isBaby).count();
		Kit.assertTrue(h, babies >= min && babies <= max, "litter of " + babies);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 100)
	public void slimeOnMagmaSplitsIntoMagmaCubes(GameTestHelper h) {
		for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 1, z, Blocks.MAGMA_BLOCK);
		Slime s = h.spawnWithNoFreeWill(EntityType.SLIME, 2, 2, 2);
		s.setSize(2, true);
		h.runAfterDelay(5, () -> s.kill());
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
		float full = rabbit.getMaxHealth();
		rabbit.causeFallDamage(6, 1);
		slime.causeFallDamage(40, 1);
		Kit.assertTrue(h, rabbit.getHealth() == full && slime.isAlive() && slime.getHealth() == slime.getMaxHealth(), "no damage");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void vexesDieWithEvoker(GameTestHelper h) {
		var evoker = h.spawnWithNoFreeWill(EntityType.EVOKER, 1, 2, 1);
		Vex mine = h.spawnWithNoFreeWill(EntityType.VEX, 2, 2, 2), wild = h.spawnWithNoFreeWill(EntityType.VEX, 3, 2, 3);
		mine.setOwner(evoker);
		evoker.kill();
		Kit.assertTrue(h, !mine.isAlive() && wild.isAlive(), "only the summoned vex dies");
		wild.remove();
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void snowGolemDropsNamedHead(GameTestHelper h) {
		var golem = h.spawnWithNoFreeWill(EntityType.SNOW_GOLEM, 1, 2, 1);
		golem.setCustomName(new net.minecraft.network.chat.TextComponent("Tester_1"));
		var witch = h.spawnWithNoFreeWill(EntityType.WITCH, 3, 2, 3);
		golem.hurt(DamageSource.mobAttack(witch), 1000);
		Kit.assertItem(h, Items.PLAYER_HEAD);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void renamingCostsNoAnvilDurability(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, Blocks.ANVIL);
		Player p = player(h, ItemStack.EMPTY);
		p.giveExperienceLevels(300);
		for (int i = 0; i < 60; i++) {
			AnvilMenu m = new AnvilMenu(0, p.inventory, ContainerLevelAccess.create(h.getLevel(), h.absolutePos(pos)));
			m.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
			m.setItemName("n" + i);
			m.getSlot(2).onTake(p, m.getSlot(2).getItem());
		}
		h.assertBlockPresent(Blocks.ANVIL, pos);
		h.succeed();
	}

	/** The menu tells its cost to the client only. */
	private static int[] cost(AnvilMenu m) {
		int[] cost = {-1};
		m.addSlotListener(new net.minecraft.world.inventory.ContainerListener() {
			@Override
			public void refreshContainer(net.minecraft.world.inventory.AbstractContainerMenu menu, net.minecraft.core.NonNullList<ItemStack> items) {}

			@Override
			public void slotChanged(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot, ItemStack s) {}

			@Override
			public void setContainerData(net.minecraft.world.inventory.AbstractContainerMenu menu, int id, int value) {
				if (id == 0) cost[0] = value;
			}
		});
		return cost;
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void tomeRaisesOnePastMaximum(GameTestHelper h) {
		var loot = Enchantments.MOB_LOOTING;
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), tome = new ItemStack(Content.item("ancient_tome"));
		PqItems.TOME.set(tome, loot);
		Kit.assertTrue(h, ToolHooks.applyTome(sword, tome).isEmpty(), "needs the enchantment first");
		sword.enchant(loot, 3);
		ItemStack four = ToolHooks.applyTome(sword, tome);
		Kit.assertTrue(h, EnchantmentHelper.getItemEnchantmentLevel(loot, four) == 4, "looting IV");
		Kit.assertTrue(h, ToolHooks.applyTome(four, tome).isEmpty(), "no looting V");
		Player p = player(h, ItemStack.EMPTY);
		AnvilMenu m = new AnvilMenu(0, p.inventory, ContainerLevelAccess.create(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))));
		int[] cost = cost(m);
		m.getSlot(0).set(sword);
		m.getSlot(1).set(tome);
		Kit.assertTrue(h, EnchantmentHelper.getItemEnchantmentLevel(loot, m.getSlot(2).getItem()) == 4 && cost[0] == Features.opt("ancient_tomes", "xp_cost"), "anvil offers it for " + cost[0]);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void beaconBeamTurns(GameTestHelper h) {
		BlockPos b = new BlockPos(1, 1, 1);
		h.setBlock(b, Blocks.BEACON);
		Kit.assertTrue(h, ToolHooks.trace(h.getLevel(), h.absolutePos(b)) == null, "straight beam is vanilla's");
		BlockState east = Content.block("blue_corundum_cluster").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST);
		h.setBlock(1, 3, 1, east);
		Kit.assertTrue(h, ToolHooks.trace(h.getLevel(), h.absolutePos(b)).isEmpty(), "sideways beam goes nowhere");
		h.setBlock(3, 3, 1, Content.block("red_corundum_cluster").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
		h.setBlock(2, 3, 1, Blocks.RED_STAINED_GLASS);
		var beams = ToolHooks.trace(h.getLevel(), h.absolutePos(b));
		Kit.assertTrue(h, !beams.isEmpty() && beams.get(beams.size() - 1).dir() == Direction.UP && beams.get(beams.size() - 1).from().equals(h.absolutePos(new BlockPos(3, 3, 1))) && beams.get(beams.size() - 1).strength() < 1, "beams " + beams);
		h.setBlock(3, 5, 1, Blocks.STONE);
		Kit.assertTrue(h, ToolHooks.trace(h.getLevel(), h.absolutePos(b)).isEmpty(), "blocked beam");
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
		Kit.assertTrue(h, PqItems.SEEDS.get(p.getMainHandItem()).count() == 4 && drop.removed, "seeds are in the pouch");
		Kit.assertTrue(h, p.inventory.countItem(Items.CARROT) == 1 && p.inventory.countItem(Items.WHEAT_SEEDS) == 0, "others go to the inventory");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void slimeBucketRoundTrip(GameTestHelper h) {
		Slime s = h.spawnWithNoFreeWill(EntityType.SLIME, 1, 2, 1);
		s.setSize(1, true);
		s.setCustomName(new net.minecraft.network.chat.TextComponent("Gel"));
		Player p = player(h, new ItemStack(Items.BUCKET));
		click(h, p, s);
		Kit.assertTrue(h, p.getMainHandItem().getItem() == Content.item("slime_bucket") && s.removed, "caught");
		h.setBlock(1, 1, 1, Blocks.STONE);
		BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
		p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
		Kit.assertTrue(h, p.getMainHandItem().getItem() == Items.BUCKET, "bucket returned");
		var out = Kit.entities(h, EntityType.SLIME);
		Kit.assertTrue(h, out.size() == 1 && out.get(0).getSize() == 1 && out.get(0).hasCustomName(), "one named slime");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void pikesScareOnlyInSight(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.OAK_FENCE);
		h.setBlock(1, 2, 1, Blocks.ZOMBIE_HEAD);
		Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 4, 1, 1);
		Kit.assertTrue(h, ToolHooks.nearest(z) != null, "seen");
		for (int y = 1; y <= 3; y++) for (int zz = 0; zz <= 2; zz++) h.setBlock(2, y, zz, Blocks.STONE);
		Kit.assertTrue(h, ToolHooks.nearest(z) == null, "hidden behind a wall");
		z.remove();
		h.succeed();
	}

	private static void layers(ItemStack banner, int n) {
		BannerPattern.Builder b = new BannerPattern.Builder();
		for (int i = 0; i < n; i++) b.addPattern(BannerPattern.STRIPE_TOP, DyeColor.RED);
		net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
		t.put("Patterns", b.toListTag());
		banner.addTagElement("BlockEntityTag", t);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void bannerTakesSixteenLayers(GameTestHelper h) {
		ItemStack banner = new ItemStack(Items.WHITE_BANNER);
		layers(banner, 10);
		Player p = player(h, ItemStack.EMPTY);
		LoomMenu m = new LoomMenu(0, p.inventory, ContainerLevelAccess.create(h.getLevel(), h.absolutePos(BlockPos.ZERO)));
		m.getSlot(0).set(banner);
		m.getSlot(1).set(new ItemStack(Items.RED_DYE));
		Kit.assertTrue(h, m.clickMenuButton(p, 1) && !m.getSlot(3).getItem().isEmpty(), "eleventh layer");
		layers(banner, 16);
		m.getSlot(0).set(banner);
		Kit.assertTrue(h, m.getSlot(3).getItem().isEmpty(), "no seventeenth layer");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void quillTradesAreLoaded(GameTestHelper h) {
		// trades are code in this version: ask for what a cartographer of the second level can offer
		Villager v = h.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
		v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.CARTOGRAPHER).setLevel(2));
		boolean found = false;
		for (var t : Trades.join(v, new VillagerTrades.ItemListing[0])) {
			PqItems.Quill q = PqItems.QUILL.get(t.getOffer(v, h.getLevel().getRandom()).getResult());
			found |= q != null && q.toString().contains("minecraft:desert");
		}
		Kit.assertTrue(h, found, "trade is offered");
		h.succeed();
	}
}
