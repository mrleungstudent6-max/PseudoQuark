package io.github.pseudoquark.item;

import com.mojang.serialization.Codec;
import io.github.pseudoquark.PseudoQuark;
import java.util.*;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Everything read from or kept on an item stack goes through here: in this version all of it lives in the stack's NBT tag. */
public final class ItemData {
	/** One of our own values, kept in a compound named after the mod. */
	public record Key<T>(String id, Codec<T> codec) {
		public boolean on(ItemStack s) {
			CompoundTag t = s.getTagElement(PseudoQuark.ID);
			return t != null && t.contains(id);
		}

		/** Null when there is none. */
		public T get(ItemStack s) {
			CompoundTag t = s.getTagElement(PseudoQuark.ID);
			return t == null || !t.contains(id) ? null : codec.parse(NbtOps.INSTANCE, t.get(id)).result().orElse(null);
		}

		public void set(ItemStack s, T value) {
			codec.encodeStart(NbtOps.INSTANCE, value).resultOrPartial(PseudoQuark.LOG::error).ifPresent(v -> s.getOrCreateTagElement(PseudoQuark.ID).put(id, v));
		}

		/** Leaves no empty tags behind, or the stack would not merge with untouched ones. True when there was something to remove. */
		public boolean remove(ItemStack s) {
			if (!on(s)) return false;
			CompoundTag t = s.getTagElement(PseudoQuark.ID);
			t.remove(id);
			if (t.isEmpty()) s.removeTagKey(PseudoQuark.ID);
			return true;
		}
	}

	/** For keys that are merely there or not. */
	public static final Codec<Unit> UNIT = Codec.BOOL.xmap(b -> Unit.INSTANCE, u -> true);

	public enum Unit {
		INSTANCE
	}

	private ItemData() {}

	/** Nothing but the plain item. */
	public static boolean plain(ItemStack s) {
		return !s.hasTag();
	}

	public static boolean same(ItemStack a, ItemStack b) {
		return ItemStack.isSameItemSameTags(a, b);
	}

	public static ItemStack copy(ItemStack s, int n) {
		ItemStack c = s.copy();
		c.setCount(n);
		return c;
	}

	/** Null when the stack was never named. */
	public static Component customName(ItemStack s) {
		return s.hasCustomHoverName() ? s.getHoverName() : null;
	}

	public static void name(ItemStack s, Component name) {
		s.setHoverName(name);
	}

	// ------------------------------------------------------------ enchantments

	/** Of the item, or those stored in a book. */
	public static Map<Enchantment, Integer> enchantments(ItemStack s) {
		return EnchantmentHelper.getEnchantments(s);
	}

	public static void enchantments(ItemStack s, Map<Enchantment, Integer> all) {
		// vanilla adds to what a book already holds
		if (s.is(Items.ENCHANTED_BOOK)) s.removeTagKey(EnchantedBookItem.TAG_STORED_ENCHANTMENTS);
		EnchantmentHelper.setEnchantments(all, s);
	}

	// ------------------------------------------------------------ colours

	/** RGB, or null when not dyed. */
	public static Integer dyed(ItemStack s) {
		CompoundTag t = s.getTagElement(ItemStack.TAG_DISPLAY);
		return t != null && t.contains(ItemStack.TAG_COLOR, Tag.TAG_ANY_NUMERIC) ? (Integer) t.getInt(ItemStack.TAG_COLOR) : null;
	}

	public static void dye(ItemStack s, int rgb) {
		s.getOrCreateTagElement(ItemStack.TAG_DISPLAY).putInt(ItemStack.TAG_COLOR, rgb);
	}

	public static int rgb(DyeColor d) {
		float[] c = d.getTextureDiffuseColors();
		return Math.round(c[0] * 255) << 16 | Math.round(c[1] * 255) << 8 | Math.round(c[2] * 255);
	}

	/** The form in which this version hands colours to its renderers. */
	public static float[] floats(int rgb) {
		return new float[] {(rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F};
	}

	// ------------------------------------------------------------ items inside of a shulker box item

	public static NonNullList<ItemStack> contents(ItemStack box) {
		NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
		CompoundTag t = BlockItem.getBlockEntityData(box);
		if (t != null) ContainerHelper.loadAllItems(t, items);
		return items;
	}

	/** An emptied box is like a new one. */
	public static void contents(ItemStack box, NonNullList<ItemStack> items) {
		CompoundTag old = BlockItem.getBlockEntityData(box), t = old == null ? new CompoundTag() : old.copy();
		t.remove("Items");
		t.remove("id");
		ContainerHelper.saveAllItems(t, items, false);
		BlockItem.setBlockEntityData(box, BlockEntityType.SHULKER_BOX, t);
	}

	// ------------------------------------------------------------ wear and use

	public static boolean creative(LivingEntity e) {
		return e instanceof Player p && p.getAbilities().instabuild;
	}

	public static void consume(ItemStack s, int n, LivingEntity user) {
		if (!creative(user)) s.shrink(n);
	}

	public static void hurt(ItemStack s, int n, LivingEntity user, InteractionHand hand) {
		s.hurtAndBreak(n, user, e -> e.broadcastBreakEvent(hand));
	}

	/** How far a player reaches; a fixed value in this version. */
	public static double reach(Player p) {
		return p.getAbilities().instabuild ? 5 : 4.5;
	}
}
