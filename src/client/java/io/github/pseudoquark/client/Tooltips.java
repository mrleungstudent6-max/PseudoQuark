package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import java.util.*;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.saveddata.maps.*;

/** Extra tooltip pictures. Vanilla's text stays; anything that already has a picture (bundles) is left alone. */
public final class Tooltips {
	private static final String F = "improved_tooltips";
	private static final List<Item> GEAR = List.of(Items.DIAMOND_SWORD, Items.DIAMOND_SPEAR, Items.MACE, Items.TRIDENT, Items.DIAMOND_AXE, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE, Items.BOW, Items.CROSSBOW, Items.FISHING_ROD, Items.SHEARS, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.ELYTRA, Items.SHIELD);

	public record Picture(ItemStack stack) implements TooltipComponent {}

	private record Stat(ItemStack icon, String text) {}

	private Tooltips() {}

	private static List<ItemStack> contents(ItemStack s) {
		ItemContainerContents c = s.get(DataComponents.CONTAINER);
		if (c == null || !(s.getItem() instanceof BlockItem b) || !(b.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock)) return List.of();
		net.minecraft.core.NonNullList<ItemStack> out = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
		c.copyInto(out);
		return out.stream().allMatch(ItemStack::isEmpty) ? List.of() : out;
	}

	private static List<ItemStack> suitable(ItemStack s) {
		ItemEnchantments e = s.get(DataComponents.STORED_ENCHANTMENTS);
		if (e == null || e.isEmpty()) return List.of();
		return GEAR.stream().map(ItemStack::new).filter(i -> e.keySet().stream().anyMatch(h -> h.value().canEnchant(i))).toList();
	}

	private static List<Stat> stats(ItemStack s) {
		ItemAttributeModifiers m = s.get(DataComponents.ATTRIBUTE_MODIFIERS);
		if (m == null) return List.of();
		Map<Holder<Attribute>, Double> sum = new LinkedHashMap<>();
		for (ItemAttributeModifiers.Entry e : m.modifiers()) if (e.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) sum.merge(e.attribute(), e.modifier().amount(), Double::sum);
		List<Stat> out = new ArrayList<>();
		sum.forEach((a, v) -> {
			Item icon = a.is(Attributes.ATTACK_DAMAGE) ? Items.IRON_SWORD : a.is(Attributes.ATTACK_SPEED) ? Items.CLOCK : a.is(Attributes.ARMOR) ? Items.IRON_CHESTPLATE : a.is(Attributes.ARMOR_TOUGHNESS) ? Items.DIAMOND : a.is(Attributes.KNOCKBACK_RESISTANCE) ? Items.ANVIL : null;
			if (icon == null || v == 0) return;
			double shown = a.is(Attributes.ATTACK_DAMAGE) ? v + 1 : a.is(Attributes.ATTACK_SPEED) ? v + 4 : a.is(Attributes.KNOCKBACK_RESISTANCE) ? v * 10 : v;
			out.add(new Stat(new ItemStack(icon), String.format(Locale.ROOT, shown == Math.rint(shown) ? "%.0f" : "%.1f", shown)));
		});
		return out;
	}

	/** Called for items without a vanilla tooltip picture. */
	public static Optional<TooltipComponent> picture(ItemStack s) {
		if (!Features.on(F)) return Optional.empty();
		boolean any = Features.opt(F, "shulker") != 0 && !contents(s).isEmpty() || Features.opt(F, "map") != 0 && s.has(DataComponents.MAP_ID) || Features.opt(F, "enchanted_book") != 0 && !suitable(s).isEmpty() || !stats(s).isEmpty();
		return any ? Optional.of(new Picture(s)) : Optional.empty();
	}

	private static class View implements ClientTooltipComponent {
		private final List<ItemStack> grid;
		private final List<Stat> stats;
		private final MapId map;
		private final MapItemSavedData data;

		View(ItemStack s) {
			List<ItemStack> g = Features.opt(F, "shulker") != 0 ? contents(s) : List.of();
			grid = g.isEmpty() && Features.opt(F, "enchanted_book") != 0 ? suitable(s) : g;
			stats = stats(s);
			map = Features.opt(F, "map") != 0 ? s.get(DataComponents.MAP_ID) : null;
			data = map == null || Minecraft.getInstance().level == null ? null : MapItem.getSavedData(map, Minecraft.getInstance().level);
		}

		@Override
		public int getHeight(Font font) {
			return (grid.isEmpty() ? 0 : (grid.size() + 8) / 9 * 18 + 2) + (stats.isEmpty() ? 0 : 12) + (data == null ? 0 : 68);
		}

		@Override
		public int getWidth(Font font) {
			int w = 0;
			for (Stat s : stats) w += 15 + font.width(s.text);
			return Math.max(Math.max(w, Math.min(9, grid.size()) * 18), data == null ? 0 : 66);
		}

		@Override
		public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
			int sx = x;
			for (Stat s : stats) {
				g.pose().pushMatrix();
				g.pose().translate(sx, y);
				g.pose().scale(0.6F, 0.6F);
				g.fakeItem(s.icon, 0, 0);
				g.pose().popMatrix();
				g.text(font, s.text, sx + 11, y + 1, 0xFFC8C8C8);
				sx += 15 + font.width(s.text);
			}
			if (!stats.isEmpty()) y += 12;
			for (int i = 0; i < grid.size(); i++) {
				int ix = x + i % 9 * 18, iy = y + i / 9 * 18;
				g.fill(ix, iy, ix + 17, iy + 17, 0x60000000);
				g.fakeItem(grid.get(i), ix, iy);
				g.itemDecorations(font, grid.get(i), ix, iy);
			}
			if (!grid.isEmpty()) y += (grid.size() + 8) / 9 * 18 + 2;
			if (data == null) return;
			MapRenderState state = new MapRenderState();
			Minecraft.getInstance().getMapRenderer().extractRenderState(map, data, state);
			g.pose().pushMatrix();
			g.pose().translate(x + 1, y + 1);
			g.pose().scale(0.5F, 0.5F);
			g.map(state);
			g.pose().popMatrix();
		}
	}

	private static void lines(ItemStack s, Item.TooltipContext c, TooltipFlag flag, List<Component> out) {
		if (!Features.on(F)) return;
		FoodProperties food = s.get(DataComponents.FOOD);
		if (food != null && Features.opt(F, "food") != 0) out.add(Math.min(1, out.size()), Component.translatable("pseudoquark.food", food.nutrition(), String.format(Locale.ROOT, "%.1f", food.saturation())).withStyle(ChatFormatting.GOLD));
		int ticks = Features.opt(F, "fuel") != 0 ? burnTime(s) : 0;
		if (ticks > 0) out.add(Component.translatable("pseudoquark.fuel", String.format(Locale.ROOT, ticks % 200 == 0 ? "%.0f" : "%.1f", ticks / 200.0)).withStyle(ChatFormatting.GRAY));
	}

	/** Only plain numbers can be shown; the client has no loot context for computed ones. */
	private static int burnTime(ItemStack s) {
		CookingFuel f = s.get(DataComponents.COOKING_FUEL);
		if (f == null) return 0;
		var json = net.minecraft.world.item.component.CookingFuel.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, f).result();
		if (json.isEmpty() || !json.get().getAsJsonObject().get("burn_time").isJsonPrimitive()) return 0;
		var p = json.get().getAsJsonObject().get("burn_time").getAsJsonPrimitive();
		return p.isNumber() ? p.getAsInt() : 0;
	}

	static void init() {
		ItemTooltipCallback.EVENT.register(Tooltips::lines);
		ClientTooltipComponentCallback.EVENT.register(d -> d instanceof Picture p ? new View(p.stack) : null);
	}
}
