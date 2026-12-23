package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.Placement;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class PqHud {
	/** The hotbar changer is open. */
	public static boolean rows;
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final ItemStack[] SEEN = new ItemStack[SLOTS.length], SHOWN = new ItemStack[SLOTS.length];
	private static final int[] LEFT = new int[SLOTS.length];

	private PqHud() {}

	private static int total(Player p, ItemStack s) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (ItemStack.isSameItemSameComponents(p.getInventory().getItem(i), s)) n += p.getInventory().getItem(i).getCount();
		return n;
	}

	static void tick(Minecraft mc) {
		if (rows && (mc.gui.screen() != null || !Features.on("hotbar_changer"))) rows = false;
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack now = mc.player.getItemBySlot(SLOTS[i]), old = SEEN[i];
			if (LEFT[i] > 0) LEFT[i]--;
			if (old != null && !old.isEmpty() && Features.on("usage_ticker")) {
				boolean used = now.isEmpty() ? old.getCount() == 1 : ItemStack.isSameItem(now, old) && (now.getCount() < old.getCount() || now.getDamageValue() > old.getDamageValue());
				if (used && !mc.player.hasInfiniteMaterials()) {
					SHOWN[i] = now.isEmpty() ? old : now.copy();
					LEFT[i] = Math.max(1, Features.opt("usage_ticker", "duration"));
				} else if (!now.isEmpty() && !ItemStack.isSameItem(now, old)) LEFT[i] = 0;
			}
			SEEN[i] = now.copy();
		}
	}

	private static void ticker(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!Features.on("usage_ticker") || mc.player == null) return;
		int w = g.guiWidth() / 2, y = g.guiHeight() - 19, left = w - 91 - 29 - 20;
		for (int i = 0; i < SLOTS.length; i++) {
			if (LEFT[i] <= 0) continue;
			int x = i == 0 ? w + 91 + 34 : left;
			if (i != 0) left -= 20;
			ItemStack s = SHOWN[i];
			g.fakeItem(s, x, y);
			g.itemDecorations(mc.font, s, x, y, s.isDamageableItem() ? null : Integer.toString(total(mc.player, s)));
		}
	}

	private static void hotbarRows(GuiGraphicsExtractor g) {
		if (!rows) return;
		Minecraft mc = Minecraft.getInstance();
		int x = g.guiWidth() / 2 - 91, bottom = g.guiHeight() - 22 - 34;
		for (int r = 1; r <= 3; r++) {
			int y = bottom - r * 24;
			g.fill(x - 14, y, x + 182, y + 22, 0xB0101010);
			g.outline(x - 14, y, 196, 22, 0xFF909090);
			g.text(mc.font, Integer.toString(r), x - 9, y + 7, 0xFFFFE060);
			for (int i = 0; i < 9; i++) {
				ItemStack s = mc.player.getInventory().getItem(r * 9 + i);
				g.item(s, x + 3 + i * 20, y + 3);
				g.itemDecorations(mc.font, s, x + 3 + i * 20, y + 3);
			}
		}
	}

	/** Replaces normal key handling for the number keys while the rows are visible; true when a key was used. */
	public static void handleKeys(Minecraft mc) {
		for (int i = 0; i < mc.options.keyHotbarSlots.length; i++) while (mc.options.keyHotbarSlots[i].consumeClick()) {
			if (i < 3 && rows) {
				PseudoQuarkClient.send(Net.HOTBAR, i + 1, 0);
				rows = false;
			}
		}
	}

	private static void elytra(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		if (p == null || !Features.on("elytra_indicator") || !mc.gameMode.canHurtPlayer()) return;
		ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
		if (!chest.has(DataComponents.GLIDER)) return;
		int lines = Mth.ceil((Math.max(p.getAttributeValue(Attributes.MAX_HEALTH), Mth.ceil(p.getHealth())) + Mth.ceil(p.getAbsorptionAmount())) / 20);
		int y = g.guiHeight() - 39 - (lines - 1) * Math.max(10 - (lines - 2), 3) - 10, x = g.guiWidth() / 2 - 91 - 11;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.6F, 0.6F);
		g.fakeItem(chest, 0, 0);
		g.pose().popMatrix();
	}

	private static void aroundCrosshair(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		if (p == null || mc.level == null) return;
		int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
		for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
			if (!s.has(PqItems.ABACUS)) continue;
			if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
				int n = PqItems.Abacus.count(s, mc.level, hit.getBlockPos());
				if (n >= 0) g.text(mc.font, Component.translatable("pseudoquark.abacus", n), x + 10, y + 4, -1);
			}
			break;
		}
		if (Reach.find(mc) != null) {
			g.fill(x - 8, y - 5, x - 7, y + 6, -1);
			g.fill(x + 8, y - 5, x + 9, y + 6, -1);
			for (int dx : new int[]{-8, 6}) for (int dy : new int[]{-5, 5}) g.fill(x + dx, y + dy, x + dx + 3, y + dy + 1, -1);
		}
		Placement.Lock lock = Placement.get(p);
		if (lock != null) {
			String arrow = switch (lock.dir()) {
				case UP -> "↑";
				case DOWN -> "↓";
				default -> lock.dir().getName().substring(0, 1).toUpperCase(Locale.ROOT);
			};
			g.text(mc.font, arrow + (lock.half() == 2 ? "▀" : lock.half() == 1 ? "▄" : ""), x + 10, y - 12, 0xFF80D0FF);
		}
		if (PseudoQuarkClient.autoWalk) g.centeredText(mc.font, Component.translatable("pseudoquark.autowalk"), x, g.guiHeight() - 72, 0xFFFFFFFF);
	}

	static void init() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PseudoQuark.id("usage_ticker"), PqHud::ticker);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PseudoQuark.id("hotbar_rows"), PqHud::hotbarRows);
		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, PseudoQuark.id("elytra"), PqHud::elytra);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, PseudoQuark.id("crosshair"), PqHud::aroundCrosshair);
	}
}
