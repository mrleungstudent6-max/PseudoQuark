package io.github.pseudoquark.client;

import net.minecraft.world.entity.MobType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.EquipmentSlot;
import io.github.pseudoquark.item.ItemData;
import io.github.pseudoquark.*;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.network.chat.*;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.saveddata.maps.*;

/** Extra tooltip pictures. Vanilla's text stays; anything that already has a picture (bundles) is left alone. */
public final class Tooltips {
	private static final String F = "improved_tooltips";
	private static final List<Item> GEAR = Java8.list(Items.DIAMOND_SWORD, Items.TRIDENT, Items.DIAMOND_AXE, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE, Items.BOW, Items.CROSSBOW, Items.FISHING_ROD, Items.SHEARS, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.ELYTRA, Items.SHIELD);

	public record Picture(ItemStack stack) {}

	private record Stat(ItemStack icon, String text) {}

	private Tooltips() {}

	private static List<ItemStack> contents(ItemStack s) {
		if (!(s.getItem() instanceof BlockItem b) || !(b.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock)) return Java8.list();
		net.minecraft.core.NonNullList<ItemStack> out = ItemData.contents(s);
		return out.stream().allMatch(ItemStack::isEmpty) ? Java8.list() : out;
	}

	private static List<ItemStack> suitable(ItemStack s) {
		if (s.getItem() != Items.ENCHANTED_BOOK) return Java8.list();
		Set<Enchantment> all = ItemData.enchantments(s).keySet();
		return GEAR.stream().map(ItemStack::new).filter(i -> all.stream().anyMatch(e -> e.canEnchant(i))).collect(Java8.toList());
	}

	private static List<Stat> stats(ItemStack s) {
		Map<Attribute, Double> sum = new LinkedHashMap<>();
		// a modifier without a slot is reported for each of them
		Set<Object> seen = new HashSet<>();
		for (EquipmentSlot slot : EquipmentSlot.values()) s.getAttributeModifiers(slot).forEach((a, m) -> {
			if (m.getOperation() == AttributeModifier.Operation.ADDITION && seen.add(Java8.entry(a, m.getId()))) sum.merge(a, m.getAmount(), Double::sum);
		});
		List<Stat> out = new ArrayList<>();
		sum.forEach((a, v) -> {
			Item icon = a == Attributes.ATTACK_DAMAGE ? Items.IRON_SWORD : a == Attributes.ATTACK_SPEED ? Items.CLOCK : a == Attributes.ARMOR ? Items.IRON_CHESTPLATE : a == Attributes.ARMOR_TOUGHNESS ? Items.DIAMOND : a == Attributes.KNOCKBACK_RESISTANCE ? Items.ANVIL : null;
			if (icon == null || v == 0) return;
			// like the vanilla line of this version, which counts Sharpness
			double shown = a == Attributes.ATTACK_DAMAGE ? v + 1 + EnchantmentHelper.getDamageBonus(s, MobType.UNDEFINED) : a == Attributes.ATTACK_SPEED ? v + 4 : a == Attributes.KNOCKBACK_RESISTANCE ? v * 10 : v;
			out.add(new Stat(new ItemStack(icon), String.format(Locale.ROOT, shown == Math.rint(shown) ? "%.0f" : "%.1f", shown)));
		});
		return out;
	}

	/** Called for items without a vanilla tooltip picture. */
	public static Optional<Picture> picture(ItemStack s) {
		if (!Features.on(F)) return Optional.empty();
		boolean any = Features.opt(F, "shulker") != 0 && !contents(s).isEmpty() || Features.opt(F, "map") != 0 && s.getItem() == Items.FILLED_MAP || Features.opt(F, "enchanted_book") != 0 && !suitable(s).isEmpty() || !stats(s).isEmpty();
		return any ? Optional.of(new Picture(s)) : Optional.empty();
	}

	public static final class View {
		private final List<ItemStack> grid;
		private final List<Stat> stats;
		private final MapItemSavedData data;

		View(ItemStack s) {
			List<ItemStack> g = Features.opt(F, "shulker") != 0 ? contents(s) : Java8.list();
			grid = g.isEmpty() && Features.opt(F, "enchanted_book") != 0 ? suitable(s) : g;
			stats = stats(s);
			data = Features.opt(F, "map") == 0 || s.getItem() != Items.FILLED_MAP || Minecraft.getInstance().level == null ? null : MapItem.getSavedData(s, Minecraft.getInstance().level);
		}

		public int getHeight() {
			return (grid.isEmpty() ? 0 : (grid.size() + 8) / 9 * 18 + 2) + (stats.isEmpty() ? 0 : 12) + (data == null ? 0 : 68);
		}

		public int getWidth(Font font) {
			int w = 0;
			for (Stat s : stats) w += 15 + font.width(s.text);
			return Math.max(Math.max(w, Math.min(9, grid.size()) * 18), data == null ? 0 : 66);
		}

		public void renderImage(Font font, int x, int y, PoseStack pose) {
			Draw g = new Draw(pose);
			pose.pushPose();
			// where the text of a tooltip lies
			pose.translate(0, 0, 400);
			draw(font, x, y, g);
			pose.popPose();
		}

		private void draw(Font font, int x, int y, Draw g) {
			int sx = x;
			for (Stat s : stats) {
				g.pose().pushPose();
				g.pose().translate(sx, y, 0F);
				g.pose().scale(0.6F, 0.6F, 1);
				g.renderFakeItem(s.icon, 0, 0);
				g.pose().popPose();
				g.drawString(font, s.text, sx + 11, y + 1, 0xFFC8C8C8);
				sx += 15 + font.width(s.text);
			}
			if (!stats.isEmpty()) y += 12;
			for (int i = 0; i < grid.size(); i++) {
				int ix = x + i % 9 * 18, iy = y + i / 9 * 18;
				g.fill(ix, iy, ix + 17, iy + 17, 0x60000000);
				g.renderFakeItem(grid.get(i), ix, iy);
				g.renderItemDecorations(font, grid.get(i), ix, iy);
			}
			if (!grid.isEmpty()) y += (grid.size() + 8) / 9 * 18 + 2;
			if (data == null) return;
			g.pose().pushPose();
			// a map is drawn slightly behind its place, which would put it behind the tooltip
			g.pose().translate(x + 1, y + 1, 1F);
			g.pose().scale(0.5F, 0.5F, 1);
			Minecraft.getInstance().gameRenderer.getMapRenderer().render(g.pose(), g.bufferSource(), data, true, 0xF000F0);
			g.flush();
			g.pose().popPose();
		}
	}

	public static void lines(ItemStack s, TooltipFlag flag, List<Component> out) {
		if (s.getItem() == Content.item("runic_template")) out.add(Math.min(1, out.size()), rune(PqItems.RUNE.get(s)));
		if (!Features.on(F)) return;
		FoodProperties food = s.getItem().getFoodProperties();
		if (food != null && Features.opt(F, "food") != 0) out.add(Math.min(1, out.size()), new TranslatableComponent("pseudoquark.food", food.getNutrition(), String.format(Locale.ROOT, "%.1f", food.getNutrition() * food.getSaturationModifier() * 2)).withStyle(ChatFormatting.GOLD));
		int ticks = Features.opt(F, "fuel") != 0 ? burnTime(s) : 0;
		if (ticks > 0) out.add(new TranslatableComponent("pseudoquark.fuel", String.format(Locale.ROOT, ticks % 200 == 0 ? "%.0f" : "%.1f", ticks / 200.0)).withStyle(ChatFormatting.GRAY));
	}

	/** What a template will do to the glint. */
	private static Component rune(Integer rune) {
		return (rune == null || rune == PqItems.NO_GLINT ? new TranslatableComponent("pseudoquark.rune.none") : rune == PqItems.RAINBOW ? new TranslatableComponent("pseudoquark.rune.rainbow")
			: new TranslatableComponent("pseudoquark.rune.color", new TranslatableComponent("color.minecraft." + PqItems.glint(rune).getName()))).withStyle(ChatFormatting.GRAY);
	}

	private static int burnTime(ItemStack s) {
		return Minecraft.getInstance().level == null ? 0 : net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.getFuel().getOrDefault(s.getItem(), 0);
	}

	// ------------------------------------------------------------ this version only knows tooltips of text

	/** The picture of the item whose tooltip is being drawn. */
	private static View showing;
	private static int left, top;

	public static void begin(ItemStack s) {
		showing = picture(s).map(Tooltips::view).orElse(null);
	}

	public static void end() {
		showing = null;
	}

	/** Makes room below the name with empty lines, and works out where they will be. */
	public static List<? extends FormattedCharSequence> widen(Font font, List<? extends FormattedCharSequence> lines, int x, int y, int screenWidth, int screenHeight) {
		if (showing == null || lines.isEmpty()) return lines;
		List<FormattedCharSequence> out = new ArrayList<>(lines);
		FormattedCharSequence space = FormattedCharSequence.forward(org.apache.commons.lang3.StringUtils.repeat(' ', (showing.getWidth(font) + 3) / 4), Style.EMPTY);
		for (int i = 0; i < (showing.getHeight() + 9) / 10; i++) out.add(1, space);
		int w = out.stream().mapToInt(font::width).max().orElse(0), h = 8 + (out.size() > 1 ? 2 + (out.size() - 1) * 10 : 0);
		// the same sums as in Screen.renderTooltip
		left = x + 12 + w > screenWidth ? x - 16 - w : x + 12;
		top = (y - 12 + h + 6 > screenHeight ? screenHeight - h - 6 : y - 12) + 12;
		return out;
	}

	public static void drawPicture(Font font, PoseStack pose) {
		if (showing != null) showing.renderImage(font, left, top, pose);
	}

	public static View view(Picture p) {
		return new View(p.stack);
	}
}
