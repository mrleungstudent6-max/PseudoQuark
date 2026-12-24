package io.github.pseudoquark.hooks;

import io.github.pseudoquark.platform.Hooks;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** Sorting, transferring, restocking and the other inventory helpers. All item movement happens on the server. */
public final class Inventories {
	private Inventories() {}

	// ------------------------------------------------------------ which slots may be touched

	/** Slots of the open container, or an empty list when it is not a plain storage. */
	public static List<Slot> storage(AbstractContainerMenu menu, Player p) {
		List<Slot> out = new ArrayList<>();
		if (menu instanceof InventoryMenu) return out;
		for (Slot s : menu.slots) {
			if (s.container == p.getInventory()) continue;
			// subclasses usually mean special rules (results, fuel, filters...), so those menus are left alone
			if (s.getClass() != Slot.class && s.getClass() != ShulkerBoxSlot.class || s.container instanceof CraftingContainer || s.container instanceof ResultContainer) return List.of();
			out.add(s);
		}
		return out.size() < 5 ? List.of() : out;
	}

	public static List<Slot> backpack(AbstractContainerMenu menu, Player p, boolean hotbar) {
		List<Slot> out = new ArrayList<>();
		for (Slot s : menu.slots) if (s.container == p.getInventory() && s.getContainerSlot() < 36 && (hotbar || s.getContainerSlot() >= 9)) out.add(s);
		out.sort(Comparator.comparingInt(Slot::getContainerSlot));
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
				if (!ItemStack.isSameItemSameComponents(i, m) || m.getCount() >= max) continue;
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

	private static final List<TagKey<Item>> TOOLS = List.of(ItemTags.PICKAXES, ItemTags.AXES, ItemTags.SHOVELS, ItemTags.HOES, ItemTags.SWORDS);

	private static int category(ItemStack s) {
		if (s.has(DataComponents.FOOD)) return 0;
		if (s.is(Items.TORCH)) return 1;
		if (toolKind(s) >= 0) return 2;
		if (s.has(DataComponents.TOOL) || s.getItem() instanceof ProjectileWeaponItem || s.isDamageableItem() && Equipable.get(s) == null) return 3;
		if (s.is(ItemTags.ARROWS)) return 4;
		if (Equipable.get(s) != null && s.isDamageableItem()) return 5;
		if (s.has(DataComponents.POTION_CONTENTS)) return 6;
		if (s.getItem() instanceof BlockItem) return 8;
		return 7;
	}

	private static int toolKind(ItemStack s) {
		for (int i = 0; i < TOOLS.size(); i++) if (s.is(TOOLS.get(i))) return i;
		return -1;
	}

	/** Within a category: better food, sturdier and more enchanted gear, then registry order so equal items stay together. */
	private static final Comparator<ItemStack> ORDER = Comparator.<ItemStack>comparingInt(Inventories::category)
		.thenComparingInt(s -> category(s) == 2 ? toolKind(s) : category(s) == 5 ? -Equipable.get(s).getEquipmentSlot().ordinal() : 0)
		.thenComparingDouble(s -> {
			FoodProperties f = s.get(DataComponents.FOOD);
			return f == null ? 0 : -f.nutrition() - f.saturation() / 100.0;
		})
		.thenComparingInt(s -> s.isDamageableItem() ? -s.getMaxDamage() : 0)
		.thenComparingInt(s -> BuiltInRegistries.ITEM.getId(s.getItem()))
		.thenComparingInt(s -> -EnchantmentHelper.getEnchantmentsForCrafting(s).entrySet().stream().mapToInt(e -> e.getIntValue()).sum())
		.thenComparing(s -> s.has(DataComponents.POTION_CONTENTS) ? s.getHoverName().getString() : "")
		.thenComparingInt(ItemStack::getDamageValue)
		.thenComparingInt(s -> -s.getCount());

	// ------------------------------------------------------------ transferring

	public static int transfer(List<Slot> from, List<Slot> to, boolean matching, Player p) {
		int moved = 0;
		List<ItemStack> kinds = to.stream().filter(Slot::hasItem).map(s -> s.getItem().copy()).toList();
		for (Slot s : from) {
			ItemStack in = s.getItem();
			if (in.isEmpty() || !s.mayPickup(p) || matching && kinds.stream().noneMatch(k -> ItemStack.isSameItemSameComponents(k, in))) continue;
			int before = in.getCount();
			ItemStack rest = in.copy();
			for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) for (Slot t : to) {
				if (rest.isEmpty()) break;
				if (t.hasItem() == (pass == 0)) rest = t.safeInsert(rest);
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
		if (old.isEmpty() || p.hasInfiniteMaterials() || !Features.on("automatic_tool_restock")) return;
		RESTOCKS.add(new Restock(p, hand == InteractionHand.MAIN_HAND ? p.getInventory().selected : Inventory.SLOT_OFFHAND, old));
	}

	/** After the last bite of a held food the same food moves up from the backpack; an empty bowl or bottle takes its place there. */
	public static void ateLast(ServerPlayer p, InteractionHand hand, ItemStack old) {
		if (old.getCount() != 1 || category(old) != 0 || p.hasInfiniteMaterials() || !Features.on("automatic_food_restock")) return;
		Inventory inv = p.getInventory();
		int slot = hand == InteractionHand.MAIN_HAND ? p.getInventory().selected : Inventory.SLOT_OFFHAND;
		ItemStack left = inv.getItem(slot);
		if (left.getItem() == old.getItem()) return;
		for (int i = 9; i < 36; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty() || !(ItemStack.isSameItemSameComponents(s, old))) continue;
			inv.setItem(i, left);
			inv.setItem(slot, s);
			return;
		}
	}

	private static int likeness(ItemStack old, ItemStack s) {
		int kind = toolKind(old);
		if (kind >= 0 ? toolKind(s) != kind : !s.is(old.getItem())) return -1;
		ItemEnchantments a = EnchantmentHelper.getEnchantmentsForCrafting(old), b = EnchantmentHelper.getEnchantmentsForCrafting(s);
		int score = s.is(old.getItem()) ? 50 : 0;
		for (Holder<Enchantment> e : union(a, b)) {
			boolean purpose = e.is(Enchantments.SILK_TOUCH) || e.is(Enchantments.FORTUNE) || e.is(Enchantments.LOOTING);
			if (a.getLevel(e) > 0 && b.getLevel(e) > 0) score += (purpose ? 200 : 10) + b.getLevel(e);
			else if (purpose) score -= 100;
		}
		return Math.max(0, 1000 + score);
	}

	private static Set<Holder<Enchantment>> union(ItemEnchantments a, ItemEnchantments b) {
		Set<Holder<Enchantment>> out = new HashSet<>(a.keySet());
		out.addAll(b.keySet());
		return out;
	}

	public static void flush() {
		List<Restock> todo = List.copyOf(RESTOCKS);
		RESTOCKS.clear();
		for (Restock r : todo) {
			Inventory inv = r.player.getInventory();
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
		List<Runnable> later = List.copyOf(LATER);
		LATER.clear();
		later.forEach(Runnable::run);
	}

	// ------------------------------------------------------------ hotbar rows

	public static void swapRow(Player p, int row) {
		if (row < 1 || row > 3) return;
		Inventory inv = p.getInventory();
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
		if (in.isEmpty() || !in.getItem().canFitInsideContainerItems()) return false;
		NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
		box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		int before = in.getCount();
		for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 27 && !in.isEmpty(); i++) {
			ItemStack s = items.get(i);
			if (pass == 0 && !s.isEmpty() && ItemStack.isSameItemSameComponents(s, in)) {
				int n = Math.min(in.getCount(), s.getMaxStackSize() - s.getCount());
				if (n <= 0) continue;
				s.grow(n);
				in.shrink(n);
			} else if (pass == 1 && s.isEmpty()) items.set(i, in.split(in.getMaxStackSize()));
		}
		if (in.getCount() == before) return false;
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
		return true;
	}

	private static boolean onItemClick(ItemStack inSlot, Slot slot, ItemStack carried, SlotAccess cursor, ClickAction action, Player p) {
		if (!Features.on("expanded_item_interactions") || !slot.allowModification(p) || p.isSpectator()) return false;
		if (action != (Features.opt("expanded_item_interactions", "invert_button") != 0 ? ClickAction.PRIMARY : ClickAction.SECONDARY)) return false;
		if (!carried.isEmpty()) {
			if (isBox(inSlot) && insert(inSlot, carried)) {
				slot.setChanged();
				p.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1);
				return true;
			}
			if (inSlot.is(Items.LAVA_BUCKET) && !inSlot.is(carried.getItem()) && !carried.has(DataComponents.FIRE_RESISTANT) && !isBox(carried) && !(carried.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock)) {
				cursor.set(ItemStack.EMPTY);
				p.playSound(SoundEvents.LAVA_EXTINGUISH, 0.3F, 2);
				return true;
			}
			return false;
		}
		if (slot.container != p.getInventory()) return false;
		if (isBox(inSlot)) {
			if (p instanceof ServerPlayer sp) LATER.add(() -> openBox(sp, slot.getContainerSlot(), inSlot));
			return true;
		}
		// armour and elytra; what is merely worn as a hat (pumpkins, heads) stays put, and so does horse armour
		if ((inSlot.getItem() instanceof ArmorItem || inSlot.getItem() instanceof ElytraItem) && Equipable.get(inSlot).getEquipmentSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && inSlot.getCount() == 1 && slot.getContainerSlot() < 36) {
			EquipmentSlot to = Equipable.get(inSlot).getEquipmentSlot();
			ItemStack worn = p.getItemBySlot(to);
			if (EnchantmentHelper.has(worn, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) && !p.hasInfiniteMaterials()) return false;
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
			box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems());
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
			if (!loading && present()) box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
		}
	}

	private static void openBox(ServerPlayer p, int slot, ItemStack box) {
		if (p.getInventory().getItem(slot) != box || !p.isAlive() || !p.containerMenu.getCarried().isEmpty()) return;
		HeldBox held = new HeldBox(p.getInventory(), slot, box);
		p.openMenu(new SimpleMenuProvider((id, inv, player) -> new ShulkerBoxMenu(id, inv, held) {
			@Override
			public void clicked(int index, int button, ClickType input, Player who) {
				// the box itself must not move while its contents are on screen
				if (!held.present() || index >= 0 && index < slots.size() && slots.get(index).container == inv && slots.get(index).getContainerSlot() == slot || input == ClickType.SWAP && button == slot) return;
				super.clicked(index, button, input, who);
			}
		}, box.getHoverName()));
	}

	// ------------------------------------------------------------ armour stands

	private static InteractionResult swapArmor(Player p, ArmorStand stand) {
		if (p.level().isClientSide()) return InteractionResult.SUCCESS;
		boolean any = false;
		for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
			ItemStack mine = p.getItemBySlot(slot), theirs = stand.getItemBySlot(slot);
			if (mine.isEmpty() && theirs.isEmpty() || EnchantmentHelper.has(mine, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) && !p.hasInfiniteMaterials()) continue;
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
		if (!sort(slots, p)) p.displayClientMessage(Component.translatable("pseudoquark.sort.unsafe"), true);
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
