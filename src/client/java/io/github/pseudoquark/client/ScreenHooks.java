package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import io.github.pseudoquark.client.mixin.ContainerScreenAccess;
import io.github.pseudoquark.hooks.Inventories;
import java.util.*;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;

/** Buttons and keys added to existing screens. */
public final class ScreenHooks {
	private static String search = "";
	private static boolean shiftLocked, emotePanel;

	private ScreenHooks() {}

	// ------------------------------------------------------------ search

	/** Plain text matches anywhere in the name, enchantments or potion; "quoted text" must be the whole name. */
	public static boolean matches(ItemStack s, String query) {
		String q = query.trim().toLowerCase(Locale.ROOT);
		if (q.isEmpty()) return true;
		if (s.isEmpty()) return false;
		List<String> names = new ArrayList<>(List.of(s.getHoverName().getString()));
		for (var type : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
			ItemEnchantments e = s.get(type);
			if (e != null) e.keySet().forEach(h -> {
				names.add(h.value().description().getString());
				names.add(Enchantment.getFullname(h, e.getLevel(h)).getString());
			});
		}
		var potion = s.get(DataComponents.POTION_CONTENTS);
		if (potion != null) potion.getAllEffects().forEach(e -> names.add(Component.translatable(e.getDescriptionId()).getString()));
		boolean exact = q.length() > 1 && q.startsWith("\"") && q.endsWith("\"");
		String needle = exact ? q.substring(1, q.length() - 1) : q.replace("\"", "");
		return names.stream().map(n -> n.toLowerCase(Locale.ROOT)).anyMatch(n -> exact ? n.equals(needle) : n.contains(needle));
	}

	public static boolean dimmed(Slot slot) {
		return !search.isEmpty() && Features.on("chest_searching") && !matches(slot.getItem(), search);
	}

	public static void setSearch(String s) {
		search = s;
	}

	// ------------------------------------------------------------ containers

	private static Button button(String symbol, String tip, Button.OnPress press) {
		return Button.builder(Component.literal(symbol), press).size(14, 14).tooltip(Tooltip.create(Component.translatable(tip))).build();
	}

	private static void container(Minecraft mc, AbstractContainerScreen<?> screen) {
		search = "";
		if (screen instanceof CreativeModeInventoryScreen || mc.player == null) return;
		AbstractContainerMenu menu = screen.getMenu();
		boolean box = !Inventories.storage(menu, mc.player).isEmpty();
		ContainerScreenAccess at = (ContainerScreenAccess) screen;
		record Placed(AbstractWidget w, int dx, int dy, boolean bottom) {}
		List<Placed> own = new ArrayList<>();
		if (Features.on("inventory_sorting")) {
			if (box) own.add(new Placed(button("⇅", "pseudoquark.sort", b -> PseudoQuarkClient.send(Net.SORT_CONTAINER, 0, 0)), 2, 16, false));
			if (box || screen instanceof InventoryScreen) own.add(new Placed(button("⇅", "pseudoquark.sort", b -> PseudoQuarkClient.send(Net.SORT_PLAYER, 0, 0)), 2, -83, true));
		}
		if (box && Features.on("easy_transferring")) {
			own.add(new Placed(button("▲", "pseudoquark.insert", b -> PseudoQuarkClient.send(Net.INSERT, mc.hasShiftDown() ^ shiftLocked ? 1 : 0, 0)), 2, -67, true));
			own.add(new Placed(button("▼", "pseudoquark.extract", b -> PseudoQuarkClient.send(Net.EXTRACT, mc.hasShiftDown() ^ shiftLocked ? 1 : 0, 0)), 2, -51, true));
			own.add(new Placed(button(shiftLocked ? "●" : "○", "pseudoquark.lockshift", b -> {
				shiftLocked = !shiftLocked;
				b.setMessage(Component.literal(shiftLocked ? "●" : "○"));
			}), 2, -35, true));
		}
		if (box && Features.on("chest_searching")) {
			EditBox e = new EditBox(mc.font, 78, 12, Component.translatable("pseudoquark.search"));
			e.setHint(Component.translatable("pseudoquark.search"));
			e.setResponder(ScreenHooks::setSearch);
			own.add(new Placed(e, -84, 3, false));
		}
		own.forEach(p -> Screens.getWidgets(screen).add(p.w));
		// follows the window when the recipe book pushes it aside
		ScreenEvents.beforeExtract(screen).register((s, g) -> own.forEach(p -> p.w.setPosition(at.pseudoquark$left() + at.pseudoquark$width() + p.dx, at.pseudoquark$top() + (p.bottom ? at.pseudoquark$height() : 0) + p.dy)));
		ScreenEvents.remove(screen).register(s -> search = "");
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, key) -> {
			boolean combo = mc.options.keyChat.matches(key) && mc.hasShiftDown() || KeyMappingHelper.isActiveAndMatches(PseudoQuarkClient.SHARE, key);
			SlotWidget hovered = at.pseudoquark$hovered();
			if (!combo || s.isInputCaptured() || hovered == null || !hovered.slot().hasItem() || !Features.on("item_sharing")) return true;
			PseudoQuarkClient.send(Net.SHARE, menu.slots.indexOf(hovered.slot()), 0);
			return false;
		});
		if (screen instanceof AbstractRecipeBookScreen<?>) ScreenEvents.afterExtract(screen).register((s, g) -> Microcrafting.draw(g, at.pseudoquark$left(), at.pseudoquark$top()));
	}

	// ------------------------------------------------------------ other screens

	/** Presses the first Back / Done / Cancel style button; false when the screen has none. */
	public static boolean back(Screen screen) {
		for (Component text : List.of(CommonComponents.GUI_BACK, CommonComponents.GUI_DONE, CommonComponents.GUI_CANCEL, CommonComponents.GUI_NO, Component.translatable("menu.returnToGame"))) {
			AbstractButton b = find(screen.children(), text.getString());
			if (b == null) continue;
			AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
			b.onPress(new net.minecraft.client.input.MouseButtonInfo(0, 0));
			return true;
		}
		return false;
	}

	private static AbstractButton find(List<? extends GuiEventListener> in, String text) {
		for (GuiEventListener e : in) {
			if (e instanceof AbstractButton b && b.active && b.isVisible() && b.getMessage().getString().equals(text)) return b;
			if (e instanceof net.minecraft.client.gui.components.events.ContainerEventHandler c && find(c.children(), text) instanceof AbstractButton b) return b;
		}
		return null;
	}

	private static void chat(ChatScreen screen) {
		List<Button> panel = new ArrayList<>();
		int x = screen.width - 160, y = screen.height - 40;
		for (int i = 0; i < Net.EMOTES.size(); i++) {
			int n = i;
			Button b = Button.builder(Component.translatable("emote.pseudoquark." + Net.EMOTES.get(i)), q -> PseudoQuarkClient.send(Net.EMOTE, n, 0)).bounds(x + i % 3 * 52, y - 68 + i / 3 * 17, 50, 15).build();
			b.setVisible(emotePanel);
			panel.add(b);
		}
		Screens.getWidgets(screen).addAll(panel);
		Screens.getWidgets(screen).add(Button.builder(Component.translatable("pseudoquark.emotes"), q -> {
			emotePanel = !emotePanel;
			panel.forEach(b -> b.setVisible(emotePanel));
		}).bounds(x + 104, y + 2, 50, 15).build());
	}

	static void init() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> c) container(mc, c);
			if (screen instanceof ChatScreen c && Features.on("emotes")) chat(c);
			if (screen instanceof OptionsScreen) Screens.getWidgets(screen).add(Button.builder(Component.literal("PQ"), b -> mc.gui.setScreen(new ConfigScreen(screen))).bounds(w - 26, 6, 20, 20).tooltip(Tooltip.create(Component.translatable("pseudoquark.config.title"))).build());
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !(Features.on("back_button") && KeyMappingHelper.isActiveAndMatches(PseudoQuarkClient.BACK, e) && back(s)));
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> !(Features.on("back_button") && !s.isInputCaptured() && KeyMappingHelper.isActiveAndMatches(PseudoQuarkClient.BACK, e) && back(s)));
		});
	}
}
