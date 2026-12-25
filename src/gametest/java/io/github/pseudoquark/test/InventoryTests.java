package io.github.pseudoquark.test;

import io.github.pseudoquark.item.ItemData;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import java.util.*;
import io.github.pseudoquark.platform.Hooks;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;

public class InventoryTests {
	@SuppressWarnings("removal")
	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer p = Kit.serverPlayer(h);
		p.setGameMode(GameType.SURVIVAL);
		Kit.move(p, h.absoluteVec(new Vec3(1.5, 2, 1.5)));
		p.inventory.clearContent();
		return p;
	}

	private static void done(GameTestHelper h, ServerPlayer p) {
		h.getLevel().getServer().getPlayerList().remove(p);
		h.succeed();
	}

	private static ChestBlockEntity open(GameTestHelper h, ServerPlayer p) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, Blocks.CHEST);
		ChestBlockEntity chest = ((ChestBlockEntity) h.getBlockEntity(pos));
		p.openMenu(chest);
		return chest;
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void sortingMergesAndKeepsEverything(GameTestHelper h) {
		ServerPlayer p = player(h);
		ChestBlockEntity chest = open(h, p);
		int[] n = {40, 40, 3};
		chest.setItem(3, new ItemStack(Items.STONE, 40));
		chest.setItem(9, new ItemStack(Items.IRON_PICKAXE));
		chest.setItem(11, new ItemStack(Items.STONE, 40));
		chest.setItem(20, new ItemStack(Items.BREAD, 3));
		Net.handle(p, new Net.Act(Net.SORT_CONTAINER, 0, 0));
		Kit.assertTrue(h, chest.getItem(0).getItem() == Items.BREAD && chest.getItem(1).getItem() == Items.IRON_PICKAXE && chest.getItem(2).getCount() == 64 && chest.getItem(3).getCount() == 16 && chest.getItem(4).isEmpty(), "sorted");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void hotbarIsNotSortedByDefault(GameTestHelper h) {
		ServerPlayer p = player(h);
		p.inventory.setItem(5, new ItemStack(Items.DIRT));
		p.inventory.setItem(30, new ItemStack(Items.APPLE));
		Net.handle(p, new Net.Act(Net.SORT_PLAYER, 0, 0));
		Kit.assertTrue(h, p.inventory.getItem(5).getItem() == Items.DIRT && p.inventory.getItem(9).getItem() == Items.APPLE, "hotbar untouched");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void furnaceIsNeverSorted(GameTestHelper h) {
		ServerPlayer p = player(h);
		h.setBlock(1, 1, 1, Blocks.FURNACE);
		var be = ((net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1)));
		be.setItem(2, new ItemStack(Items.IRON_INGOT, 5));
		p.openMenu(be);
		Net.handle(p, new Net.Act(Net.SORT_CONTAINER, 0, 0));
		Net.handle(p, new Net.Act(Net.EXTRACT, 0, 0));
		Kit.assertTrue(h, be.getItem(2).getCount() == 5, "result stays");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void transferConservesItems(GameTestHelper h) {
		ServerPlayer p = player(h);
		ChestBlockEntity chest = open(h, p);
		chest.setItem(0, new ItemStack(Items.STONE, 60));
		p.inventory.setItem(0, new ItemStack(Items.STONE, 7));
		p.inventory.setItem(10, new ItemStack(Items.STONE, 10));
		p.inventory.setItem(11, new ItemStack(Items.DIRT, 5));
		Net.handle(p, new Net.Act(Net.INSERT, 1, 0));
		Kit.assertTrue(h, chest.countItem(Items.STONE) == 70 && chest.countItem(Items.DIRT) == 0 && p.inventory.getItem(0).getCount() == 7, "matching only, hotbar kept");
		Net.handle(p, new Net.Act(Net.INSERT, 0, 0));
		Kit.assertTrue(h, chest.countItem(Items.DIRT) == 5, "everything");
		Net.handle(p, new Net.Act(Net.EXTRACT, 0, 0));
		Kit.assertTrue(h, chest.isEmpty() && p.inventory.countItem(Items.STONE) == 77 && p.inventory.countItem(Items.DIRT) == 5, "all back");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void transferIntoFullChestLosesNothing(GameTestHelper h) {
		ServerPlayer p = player(h);
		ChestBlockEntity chest = open(h, p);
		for (int i = 0; i < 27; i++) chest.setItem(i, new ItemStack(Items.COBBLESTONE, i == 0 ? 60 : 64));
		p.inventory.setItem(9, new ItemStack(Items.COBBLESTONE, 10));
		Net.handle(p, new Net.Act(Net.INSERT, 0, 0));
		Kit.assertTrue(h, p.inventory.getItem(9).getCount() == 6 && chest.countItem(Items.COBBLESTONE) == 27 * 64, "rest stays");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void foodMovesUp(GameTestHelper h) {
		ServerPlayer p = player(h);
		p.inventory.setItem(3, new ItemStack(Items.BREAD, 4));
		p.inventory.setItem(12, new ItemStack(Items.GOLDEN_APPLE));
		p.inventory.setItem(15, new ItemStack(Items.BREAD, 5));
		p.inventory.setItem(20, new ItemStack(Items.MUSHROOM_STEW));
		eat(p, InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
		Kit.assertTrue(h, p.getMainHandItem().getCount() == 1 && p.inventory.getItem(15).getCount() == 5, "refilled too early");
		eat(p, InteractionHand.MAIN_HAND, p.getMainHandItem());
		Kit.assertTrue(h, p.getMainHandItem().getItem() == Items.BREAD && p.getMainHandItem().getCount() == 5 && p.inventory.getItem(15).isEmpty() && p.inventory.getItem(3).getCount() == 4, "bread: " + p.getMainHandItem());
		eat(p, InteractionHand.OFF_HAND, new ItemStack(Items.MUSHROOM_STEW));
		Kit.assertTrue(h, p.getOffhandItem().getItem() == Items.MUSHROOM_STEW && p.inventory.getItem(20).getItem() == Items.BOWL, "stew: " + p.getOffhandItem() + ", " + p.inventory.getItem(20));
		eat(p, InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
		Kit.assertTrue(h, p.getMainHandItem().isEmpty() && p.inventory.getItem(12).getItem() == Items.GOLDEN_APPLE, "another food was taken");
		p.inventory.setItem(15, new ItemStack(Items.BREAD, 5));
		Features.get("automatic_food_restock").enabled = false;
		eat(p, InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
		Features.get("automatic_food_restock").enabled = true;
		Kit.assertTrue(h, p.getMainHandItem().isEmpty(), "works although switched off");
		done(h, p);
	}

	private static void eat(ServerPlayer p, InteractionHand hand, ItemStack food) {
		p.setItemInHand(hand, food);
		p.startUsingItem(hand);
		for (int i = 0; i < 60 && p.isUsingItem(); i++) p.doTick();
		if (p.isUsingItem()) throw new IllegalStateException("still eating " + food);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 100)
	public void pickarangBringsTheDropsHome(GameTestHelper h) {
		ServerPlayer p = player(h);
		BlockPos ore = new BlockPos(1, 3, 5);
		h.setBlock(ore, Blocks.DIAMOND_ORE);
		ItemStack thrown = new ItemStack(Content.item("pickarang"));
		p.setItemInHand(InteractionHand.MAIN_HAND, thrown);
		thrown.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
		h.runAfterDelay(50, () -> {
			h.assertBlockPresent(Blocks.AIR, ore);
			int home = p.inventory.countItem(Content.item("pickarang")), diamonds = p.inventory.countItem(Items.DIAMOND);
			if (home != 1 || diamonds != 1) throw new IllegalStateException(home + " pickarangs and " + diamonds + " diamonds came back");
			done(h, p);
		});
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void restockPrefersSameEnchantment(GameTestHelper h) {
		ServerPlayer p = player(h);
		var silk = Enchantments.SILK_TOUCH;
		ItemStack old = new ItemStack(Items.IRON_PICKAXE), plain = new ItemStack(Items.IRON_PICKAXE), diamond = new ItemStack(Items.DIAMOND_PICKAXE);
		old.enchant(silk, 1);
		diamond.enchant(silk, 1);
		old.setDamageValue(old.getMaxDamage() - 1);
		p.setItemInHand(InteractionHand.MAIN_HAND, old);
		p.inventory.setItem(12, plain);
		p.inventory.setItem(20, diamond);
		for (int i = 0; i < 50 && !old.isEmpty(); i++) old.hurtAndBreak(1, p, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		Inventories.flush();
		Kit.assertTrue(h, p.getMainHandItem() == diamond && p.inventory.getItem(20).isEmpty() && p.inventory.getItem(12) == plain, "silk touch replaced by silk touch");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void rowSwapKeepsItems(GameTestHelper h) {
		ServerPlayer p = player(h);
		p.inventory.setItem(2, new ItemStack(Items.STICK));
		p.inventory.setItem(18 + 2, new ItemStack(Items.BONE));
		Net.handle(p, new Net.Act(Net.HOTBAR, 2, 0));
		Kit.assertTrue(h, p.inventory.getItem(2).getItem() == Items.BONE && p.inventory.getItem(20).getItem() == Items.STICK, "swapped");
		Net.handle(p, new Net.Act(Net.HOTBAR, 77, 0));
		Kit.assertTrue(h, p.inventory.getItem(2).getItem() == Items.BONE, "nonsense from the client is ignored");
		done(h, p);
	}

	private static int find(ServerPlayer p, int invSlot) {
		for (int i = 0; i < p.containerMenu.slots.size(); i++) if (p.containerMenu.slots.get(i).container == p.inventory && p.containerMenu.slots.get(i).slot == invSlot) return i;
		return -1;
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void shulkerBoxAcceptsItemsByClick(GameTestHelper h) {
		ServerPlayer p = player(h);
		p.inventory.setItem(9, new ItemStack(Items.SHULKER_BOX));
		p.inventory.setCarried(new ItemStack(Items.DIAMOND, 5));
		p.containerMenu.clicked(find(p, 9), 1, ClickType.PICKUP, p);
		NonNullList<ItemStack> in = ItemData.contents(p.inventory.getItem(9));
		Kit.assertTrue(h, p.inventory.getCarried().isEmpty() && in.get(0).getCount() == 5, "in the box");
		p.inventory.setCarried(new ItemStack(Items.SHULKER_BOX));
		p.containerMenu.clicked(find(p, 9), 1, ClickType.PICKUP, p);
		Kit.assertTrue(h, p.inventory.getCarried().getItem() == Items.SHULKER_BOX || p.inventory.getItem(9).getItem() == Items.SHULKER_BOX, "boxes do not nest");
		p.inventory.setCarried(ItemStack.EMPTY);
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void heldBoxCannotBeDuplicated(GameTestHelper h) {
		ServerPlayer p = player(h);
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		Inventories.insert(box, new ItemStack(Items.DIAMOND, 5));
		p.inventory.setItem(9, box);
		p.containerMenu.clicked(find(p, 9), 1, ClickType.PICKUP, p);
		Inventories.flush();
		Kit.assertTrue(h, p.containerMenu instanceof ShulkerBoxMenu, "opened");
		p.containerMenu.clicked(find(p, 9), 0, ClickType.PICKUP, p);
		Kit.assertTrue(h, p.inventory.getCarried().isEmpty() && p.inventory.getItem(9) == box, "the open box is stuck to its slot");
		p.containerMenu.clicked(0, 0, ClickType.QUICK_MOVE, p);
		Kit.assertTrue(h, p.inventory.countItem(Items.DIAMOND) == 5 && ItemData.contents(box).stream().noneMatch(s -> s.getItem() == Items.DIAMOND), "moved, not copied");
		p.inventory.setItem(9, ItemStack.EMPTY);
		p.containerMenu.clicked(find(p, 36 - 9), 0, ClickType.PICKUP, p);
		Kit.assertFalse(h, p.containerMenu.stillValid(p), "closes when the box is gone");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void lavaBucketSparesFireproofItems(GameTestHelper h) {
		ServerPlayer p = player(h);
		p.inventory.setItem(9, new ItemStack(Items.LAVA_BUCKET));
		for (Item keep : Java8.list(Items.NETHERITE_INGOT, Items.SHULKER_BOX)) {
			p.inventory.setCarried(new ItemStack(keep));
			p.containerMenu.clicked(find(p, 9), 1, ClickType.PICKUP, p);
			Kit.assertTrue(h, p.inventory.getItem(9).getItem() == keep || p.inventory.getCarried().getItem() == keep, keep + " survives");
			p.inventory.setCarried(ItemStack.EMPTY);
			p.inventory.setItem(9, new ItemStack(Items.LAVA_BUCKET));
		}
		p.inventory.setCarried(new ItemStack(Items.DIRT, 9));
		p.containerMenu.clicked(find(p, 9), 1, ClickType.PICKUP, p);
		Kit.assertTrue(h, p.inventory.getCarried().isEmpty() && p.inventory.getItem(9).getItem() == Items.LAVA_BUCKET, "dirt burns");
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void armorStandSwap(GameTestHelper h) {
		ServerPlayer p = player(h);
		h.setBlock(1, 1, 1, Blocks.STONE);
		var stand = h.spawn(EntityType.ARMOR_STAND, 1, 2, 1);
		stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
		p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		p.setShiftKeyDown(true);
		Hooks.useEntity(p, h.getLevel(), InteractionHand.MAIN_HAND, stand);
		Kit.assertTrue(h, p.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.DIAMOND_CHESTPLATE && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && stand.getItemBySlot(EquipmentSlot.HEAD).getItem() == Items.IRON_HELMET && stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "sets swapped");
		stand.remove();
		done(h, p);
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void lockedRotationApplies(GameTestHelper h) {
		ServerPlayer p = player(h);
		h.setBlock(1, 1, 1, Blocks.STONE);
		Kit.move(p, h.absoluteVec(new Vec3(3.5, 2, 3.5)));
		Placement.set(p, Direction.WEST.get3DDataValue() + 1, 2);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_STAIRS));
		BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
		p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
		h.assertBlockProperty(new BlockPos(1, 2, 1), BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
		h.assertBlockProperty(new BlockPos(1, 2, 1), BlockStateProperties.HALF, Half.TOP);
		Placement.set(p, 0, 0);
		Kit.assertTrue(h, Placement.get(p) == null, "unlocked");
		done(h, p);
	}
}
