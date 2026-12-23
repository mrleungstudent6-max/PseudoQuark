package io.github.pseudoquark.client;

import io.github.pseudoquark.Features;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Click a missing ingredient to craft it first; the original recipe waits in a queue. */
public final class Microcrafting {
	/** What waits, what it waits for, and how much of that existed when the step began. */
	public record Step(RecipeHolder<?> recipe, ItemStack name, List<ItemStack> need, int before) {}

	public static final Deque<Step> QUEUE = new ArrayDeque<>();
	private static int menu = -1;

	private Microcrafting() {}

	private static int count(List<ItemStack> any) {
		Player p = Minecraft.getInstance().player;
		int n = 0;
		Inventory inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) for (ItemStack s : any) if (ItemStack.isSameItem(inv.getItem(i), s)) {
			n += inv.getItem(i).getCount();
			break;
		}
		for (ItemStack s : any) if (ItemStack.isSameItem(p.containerMenu.getCarried(), s)) return n + p.containerMenu.getCarried().getCount();
		return n;
	}

	/** Prefers something that can be made right now. */
	public static RecipeHolder<?> find(List<RecipeCollection> book, List<ItemStack> wanted, RecipeHolder<?> not) {
		RecipeHolder<?> any = null;
		for (RecipeCollection c : book) for (RecipeHolder<?> e : c.getRecipes(false)) {
			if (e.equals(not) || e.value().getType() != not.value().getType() || wanted.stream().noneMatch(w -> ItemStack.isSameItem(e.value().getResultItem(c.registryAccess()), w))) continue;
			if (c.isCraftable(e)) return e;
			if (any == null) any = e;
		}
		return any;
	}

	public static void push(RecipeHolder<?> recipe, List<ItemStack> need) {
		int id = Minecraft.getInstance().player.containerMenu.containerId;
		if (menu != id) QUEUE.clear();
		menu = id;
		ItemStack name = recipe.value().getResultItem(Minecraft.getInstance().level.registryAccess());
		if (QUEUE.size() < 16) QUEUE.push(new Step(recipe, name, List.copyOf(need), count(need)));
	}

	/** The step to return to, once the missing item has been made. */
	public static Step ready() {
		if (QUEUE.isEmpty()) return null;
		Player p = Minecraft.getInstance().player;
		if (!Features.on("microcrafting_helper") || p == null || p.containerMenu.containerId != menu) {
			QUEUE.clear();
			return null;
		}
		return count(QUEUE.peek().need) > QUEUE.peek().before && p.containerMenu.getCarried().isEmpty() ? QUEUE.pop() : null;
	}

	static void draw(GuiGraphics g, int x, int y) {
		if (QUEUE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		g.drawString(mc.font, Component.translatable("pseudoquark.crafting.next", QUEUE.peek().name.getHoverName()), x + 18, y - 11, -1);
		g.renderFakeItem(QUEUE.peek().name, x, y - 16);
	}
}
