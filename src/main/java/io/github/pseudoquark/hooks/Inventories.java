package io.github.pseudoquark.hooks;

import net.minecraft.network.chat.TranslatableComponent;
import io.github.pseudoquark.item.ItemData;
import io.github.pseudoquark.platform.Hooks;
import io.github.pseudoquark.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.*;

/** Sorting, transferring, restocking and the other inventory helpers. All item movement happens on the server. */
public final class Inventories {
	private Inventories() {}

	/** Place of a slot within its container. */
	public static int index(Slot s) {
		return s.slot;
	}

	/** What lies in the slot can be taken out and put back. */
	public static boolean modifiable(Slot s, Player p) {
		return s.mayPickup(p) && s.mayPlace(s.getItem());
	}

	/** Boxes do not go into boxes. */
	public static boolean fits(ItemStack s) {
		return !(Block.byItem(s.getItem()) instanceof ShulkerBoxBlock);
	}

	/** Puts as much as possible into the slot and returns the rest. */
	public static ItemStack insert(Slot slot, ItemStack in) {
		if (in.isEmpty() || !slot.mayPlace(in)) return in;
		ItemStack there = slot.getItem();
		if (!there.isEmpty() && !ItemData.same(there, in)) return in;
		int n = Math.min(in.getCount(), Math.min(slot.getMaxStackSize(in), in.getMaxStackSize()) - there.getCount());
		if (n <= 0) return in;
		if (there.isEmpty()) slot.set(in.split(n));
		else {
			in.shrink(n);
			there.grow(n);
			slot.set(there);
		}
		return in;
	}

	// ------------------------------------------------------------ which slots may be touched

	/** Slots of the open container, or an empty list when it is not a plain storage. */
	public static List<Slot> storage(AbstractContainerMenu menu, Player p) {
		List<Slot> out = new ArrayList<>();
		if (menu instanceof InventoryMenu) return out;
		for (Slot s : menu.slots) {
			if (s.container == p.inventory) continue;
			// subclasses usually mean special rules (results, fuel, filters...), so those menus are left alone
			if (s.getClass() != Slot.class && s.getClass() != ShulkerBoxSlot.class || s.container instanceof CraftingContainer || s.container instanceof ResultContainer) return Java8.list();
			out.add(s);
		}
		return out.size() < 5 ? Java8.list() : out;
	}

	public static List<Slot> backpack(AbstractContainerMenu menu, Player p, boolean hotbar) {
		List<Slot> out = new ArrayList<>();
		for (Slot s : menu.slots) if (s.container == p.inventory && Inventories.index(s) < 36 && (hotbar || Inventories.index(s) >= 9)) out.add(s);
		out.sort(Comparator.comparingInt(Inventories::index));
		return out;
	}

	// ------------------------------------------------------------ sorting

	/** False (and nothing changes) when the slots cannot hold the sorted result. */
	public static boolean sort(List<Slot> slots, Player p) {
		if (slots.isEmpty()) return false;
		List<Slot> free = new ArrayList<>();
		List<ItemStack> items = new ArrayList<>();
		for (Slot s : slots) {
			ItemStack i = s.getItem();
			if (!i.isEmpty() && (!s.mayPickup(p) || !s.mayPlace(i) || i.getCount() > s.getMaxStackSize(i))) continue;
			free.add(s);
			if (!i.isEmpty()) items.add(i.copy());
		}
		List<ItemStack> merged = new ArrayList<>();
		for (ItemStack i : items) {
			int max = free.stream().mapToInt(s -> s.getMaxStackSize(i)).min().orElse(0);
			for (ItemStack m : merged) {
				if (i.isEmpty()) break;
				if (!ItemData.same(i, m) || m.getCount() >= max) continue;
				int n = Math.min(i.getCount(), max - m.getCount());
				m.grow(n);
				i.shrink(n);
			}
			if (!i.isEmpty()) merged.add(i);
		}
		merged.sort(ORDER);
		for (int i = 0; i < merged.size(); i++) if (!free.get(i).mayPlace(merged.get(i)) || merged.get(i).getCount() > free.get(i).getMaxStackSize(merged.get(i))) return false;
		for (int i = 0; i < free.size(); i++) {
			ItemStack next = i < merged.size() ? merged.get(i) : ItemStack.EMPTY;
			if (!ItemStack.matches(next, free.get(i).getItem())) free.get(i).set(next);
		}
		return true;
	}

	private static final List<Class<? extends Item>> TOOLS = Java8.list(PickaxeItem.class, AxeItem.class, ShovelItem.class, HoeItem.class, SwordItem.class);

	private static int category(ItemStack s) {
		if (s.isEdible()) return 0;
		if (s.getItem() == Items.TORCH) return 1;
		if (toolKind(s) >= 0) return 2;
		if (s.getItem() instanceof TieredItem || s.getItem() instanceof ShearsItem || s.getItem() instanceof TridentItem || s.getItem() instanceof ProjectileWeaponItem || s.isDamageableItem() && !worn(s)) return 3;
		if (s.getItem().is(ItemTags.ARROWS)) return 4;
		if (worn(s) && s.isDamageableItem()) return 5;
		if (s.getItem() instanceof PotionItem) return 6;
		if (s.getItem() instanceof BlockItem) return 8;
		return 7;
	}

	private static boolean worn(ItemStack s) {
		return s.getItem() == Items.SHIELD || Mob.getEquipmentSlotForItem(s).getType() == EquipmentSlot.Type.ARMOR;
	}

	private static int toolKind(ItemStack s) {
		for (int i = 0; i < TOOLS.size(); i++) if (TOOLS.get(i).isInstance(s.getItem())) return i;
		return -1;
	}

	/** Within a category: better food, sturdier and more enchanted gear, then registry order so equal items stay together. */
	private static final Comparator<ItemStack> ORDER = Comparator.<ItemStack>comparingInt(Inventories::category)
		.thenComparingInt(s -> category(s) == 2 ? toolKind(s) : category(s) == 5 ? -Mob.getEquipmentSlotForItem(s).ordinal() : 0)
		.thenComparingDouble(s -> {
			FoodProperties f = s.getItem().getFoodProperties();
			return f == null ? 0 : -f.getNutrition() - f.getNutrition() * f.getSaturationModifier() * 2 / 100.0;
		})
		.thenComparingInt(s -> s.isDamageableItem() ? -s.getMaxDamage() : 0)
		.thenComparingInt(s -> Registry.ITEM.getId(s.getItem()))
		.thenComparingInt(s -> -ItemData.enchantments(s).values().stream().mapToInt(e -> e).sum())
		.thenComparing(s -> s.getItem() instanceof PotionItem ? s.getHoverName().getString() : "")
		.thenComparingInt(ItemStack::getDamageValue)
		.thenComparingInt(s -> -s.getCount());

	// ------------------------------------------------------------ transferring

	public static int transfer(List<Slot> from, List<Slot> to, boolean matching, Player p) {
		int moved = 0;
		List<ItemStack> kinds = to.stream().filter(Slot::hasItem).map(s -> s.getItem().copy()).collect(Java8.toList());
		for (Slot s : from) {
			ItemStack in = s.getItem();
			if (in.isEmpty() || !s.mayPickup(p) || matching && kinds.stream().noneMatch(k -> ItemData.same(k, in))) continue;
			int before = in.getCount();
			ItemStack rest = in.copy();
			for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) for (Slot t : to) {
				if (rest.isEmpty()) break;
				if (t.hasItem() == (pass == 0)) rest = Inventories.insert(t, rest);
			}
			if (rest.getCount() == before) continue;
			moved += before - rest.getCount();
			s.set(rest);
		}
		return moved;
	}

	// ------------------------------------------------------------ restocking

	private record Restock(ServerPlayer player, int slot, ItemStack old) {}

	private static final List<Restock> RESTOCKS = new ArrayList<>();
	private static final List<Runnable> LATER = new ArrayList<>();

	/** Remembers that a held stack ran out; the refill happens at the end of the tick, when vanilla is done with it. */
	public static void ranOut(ServerPlayer p, InteractionHand hand, ItemStack old) {
		if (old.isEmpty() || p.abilities.instabuild || !Features.on("automatic_tool_restock")) return;
		RESTOCKS.add(new Restock(p, hand == InteractionHand.MAIN_HAND ? p.inventory.selected : 40, old));
	}

	/** After the last bite of a held food the same food moves up from the backpack; an empty bowl or bottle takes its place there. */
	public static void ateLast(ServerPlayer p, InteractionHand hand, ItemStack old) {
		if (old.getCount() != 1 || category(old) != 0 || p.abilities.instabuild || !Features.on("automatic_food_restock")) return;
		Inventory inv = p.inventory;
		int slot = hand == InteractionHand.MAIN_HAND ? p.inventory.selected : 40;
		ItemStack left = inv.getItem(slot);
		if (left.getItem() == old.getItem()) return;
		for (int i = 9; i < 36; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty() || !(ItemStack.isSame(s, old) && ItemStack.tagMatches(s, old))) continue;
			inv.setItem(i, left);
			inv.setItem(slot, s);
			return;
		}
	}

	private static int likeness(ItemStack old, ItemStack s) {
		int kind = toolKind(old);
		if (kind >= 0 ? toolKind(s) != kind : !(s.getItem() == old.getItem())) return -1;
		Map<Enchantment, Integer> a = ItemData.enchantments(old), b = ItemData.enchantments(s);
		Set<Enchantment> either = new HashSet<>(a.keySet());
		either.addAll(b.keySet());
		int score = s.getItem() == old.getItem() ? 50 : 0;
		for (Enchantment e : either) {
			boolean purpose = e == Enchantments.SILK_TOUCH || e == Enchantments.BLOCK_FORTUNE || e == Enchantments.MOB_LOOTING;
			if (a.containsKey(e) && b.containsKey(e)) score += (purpose ? 200 : 10) + b.get(e);
			else if (purpose) score -= 100;
		}
		return Math.max(0, 1000 + score);
	}

	public static void flush() {
		List<Restock> todo = Java8.copy(RESTOCKS);
		RESTOCKS.clear();
		for (Restock r : todo) {
			Inventory inv = r.player.inventory;
			if (!r.player.isAlive() || !inv.getItem(r.slot).isEmpty()) continue;
			int best = -1, score = -1;
			for (int i = 9; i < 36; i++) {
				ItemStack s = inv.getItem(i);
				int v = s.isEmpty() ? -1 : likeness(r.old, s);
				if (v > score) {
					score = v;
					best = i;
				}
			}
			if (best < 0) continue;
			ItemStack s = inv.getItem(best);
			inv.setItem(best, ItemStack.EMPTY);
			inv.setItem(r.slot, s);
		}
		List<Runnable> later = Java8.copy(LATER);
		LATER.clear();
		later.forEach(Runnable::run);
	}

	// ------------------------------------------------------------ hotbar rows

	public static void swapRow(Player p, int row) {
		if (row < 1 || row > 3) return;
		Inventory inv = p.inventory;
		for (int i = 0; i < 9; i++) {
			ItemStack a = inv.getItem(i);
			inv.setItem(i, inv.getItem(row * 9 + i));
			inv.setItem(row * 9 + i, a);
		}
	}

	// ------------------------------------------------------------ item on item clicks

	private static boolean isBox(ItemStack s) {
		return s.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock && s.getCount() == 1;
	}

	/** Puts as much of `in` into the box as fits. */
	public static boolean insert(ItemStack box, ItemStack in) {
		if (in.isEmpty() || !fits(in)) return false;
		NonNullList<ItemStack> items = ItemData.contents(box);
		int before = in.getCount();
		for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 27 && !in.isEmpty(); i++) {
			ItemStack s = items.get(i);
			if (pass == 0 && !s.isEmpty() && ItemData.same(s, in)) {
				int n = Math.min(in.getCount(), s.getMaxStackSize() - s.getCount());
				if (n <= 0) continue;
				s.grow(n);
				in.shrink(n);
			} else if (pass == 1 && s.isEmpty()) items.set(i, in.split(in.getMaxStackSize()));
		}
		if (in.getCount() == before) return false;
		ItemData.contents(box, items);
		return true;
	}

	private static boolean onItemClick(ItemStack inSlot, Slot slot, ItemStack carried, Consumer<ItemStack> cursor, boolean secondary, Player p) {
		if (!Features.on("expanded_item_interactions") || !Inventories.modifiable(slot, p) || p.isSpectator()) return false;
		if (secondary == (Features.opt("expanded_item_interactions", "invert_button") != 0)) return false;
		if (!carried.isEmpty()) {
			if (isBox(inSlot) && insert(inSlot, carried)) {
				slot.setChanged();
				p.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.8F, 1);
				return true;
			}
			if (inSlot.getItem() == Items.LAVA_BUCKET && !(inSlot.getItem() == carried.getItem()) && !carried.getItem().isFireResistant() && !isBox(carried) && !(carried.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock)) {
				cursor.accept(ItemStack.EMPTY);
				p.playSound(SoundEvents.LAVA_EXTINGUISH, 0.3F, 2);
				return true;
			}
			return false;
		}
		if (slot.container != p.inventory) return false;
		if (isBox(inSlot)) {
			if (p instanceof ServerPlayer sp) LATER.add(() -> openBox(sp, Inventories.index(slot), inSlot));
			return true;
		}
		// armour and elytra; what is merely worn as a hat (pumpkins, heads) stays put, and so does horse armour
		if ((inSlot.getItem() instanceof ArmorItem || inSlot.getItem() instanceof ElytraItem) && Mob.getEquipmentSlotForItem(inSlot).getType() == EquipmentSlot.Type.ARMOR && inSlot.getCount() == 1 && Inventories.index(slot) < 36) {
			EquipmentSlot to = Mob.getEquipmentSlotForItem(inSlot);
			ItemStack worn = p.getItemBySlot(to);
			if (EnchantmentHelper.hasBindingCurse(worn) && !p.abilities.instabuild) return false;
			p.setItemSlot(to, inSlot.copy());
			slot.set(worn.copy());
			return true;
		}
		return false;
	}

	/** A shulker box opened from the inventory: every change goes straight into the item. */
	private static final class HeldBox extends SimpleContainer {
		private final Inventory inv;
		private final int slot;
		private final ItemStack box;
		private boolean loading = true;

		HeldBox(Inventory inv, int slot, ItemStack box) {
			super(27);
			this.inv = inv;
			this.slot = slot;
			this.box = box;
			NonNullList<ItemStack> items = ItemData.contents(box);
			for (int i = 0; i < 27; i++) setItem(i, items.get(i));
			loading = false;
		}

		boolean present() {
			return inv.getItem(slot) == box && !box.isEmpty();
		}

		@Override
		public boolean stillValid(Player p) {
			return present();
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (loading || !present()) return;
			NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
			for (int i = 0; i < 27; i++) items.set(i, getItem(i));
			ItemData.contents(box, items);
		}
	}

	private static void openBox(ServerPlayer p, int slot, ItemStack box) {
		if (p.inventory.getItem(slot) != box || !p.isAlive() || !p.inventory.getCarried().isEmpty()) return;
		HeldBox held = new HeldBox(p.inventory, slot, box);
		p.openMenu(new SimpleMenuProvider((id, inv, player) -> new ShulkerBoxMenu(id, inv, held) {
			@Override
			public ItemStack clicked(int index, int button, ClickType input, Player who) {
				// the box itself must not move while its contents are on screen
				if (!held.present() || index >= 0 && index < slots.size() && slots.get(index).container == inv && Inventories.index(slots.get(index)) == slot || input == ClickType.SWAP && button == slot) return ItemStack.EMPTY;
				return super.clicked(index, button, input, who);
			}
		}, box.getHoverName()));
	}

	// ------------------------------------------------------------ armour stands

	private static InteractionResult swapArmor(Player p, ArmorStand stand) {
		if (p.level.isClientSide()) return InteractionResult.SUCCESS;
		boolean any = false;
		for (EquipmentSlot slot : Java8.list(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
			ItemStack mine = p.getItemBySlot(slot), theirs = stand.getItemBySlot(slot);
			if (mine.isEmpty() && theirs.isEmpty() || EnchantmentHelper.hasBindingCurse(mine) && !p.abilities.instabuild) continue;
			p.setItemSlot(slot, theirs.copy());
			stand.setItemSlot(slot, mine.copy());
			any = true;
		}
		return any ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	// ------------------------------------------------------------ requests from the client

	public static void sortRequest(ServerPlayer p, boolean container) {
		if (!Features.on("inventory_sorting") || !p.containerMenu.stillValid(p) || p.isSpectator()) return;
		List<Slot> slots = container ? storage(p.containerMenu, p) : backpack(p.containerMenu, p, Features.opt("inventory_sorting", "sort_hotbar") != 0);
		// the open box would lose track of its item if that moved
		if (!container) slots.removeIf(s -> p.containerMenu.slots.stream().anyMatch(o -> o.container instanceof HeldBox h && s.getItem() == h.box));
		if (!sort(slots, p)) p.displayClientMessage(new TranslatableComponent("pseudoquark.sort.unsafe"), true);
		p.containerMenu.broadcastChanges();
	}

	public static void transferRequest(ServerPlayer p, boolean insert, boolean matching) {
		if (!Features.on("easy_transferring") || !p.containerMenu.stillValid(p) || p.isSpectator()) return;
		List<Slot> box = storage(p.containerMenu, p), mine = backpack(p.containerMenu, p, false);
		if (box.isEmpty()) return;
		if (insert) transfer(mine, box, matching, p);
		else transfer(box, mine, matching, p);
		p.containerMenu.broadcastChanges();
	}

	public static void init() {
		Hooks.SERVER_TICK.add(s -> flush());
		Hooks.ITEM_CLICK.add(Inventories::onItemClick);
		Hooks.USE_ENTITY.add((p, l, hand, e) -> hand == InteractionHand.MAIN_HAND && p.isShiftKeyDown() && !p.isSpectator() && e instanceof ArmorStand stand && !stand.isMarker() && Features.on("quick_armor_swapping") ? swapArmor(p, stand) : InteractionResult.PASS);
	}
}
