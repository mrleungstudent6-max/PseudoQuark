package io.github.pseudoquark.client;

import io.github.pseudoquark.Features;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.network.chat.Component;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.*;

/** Click a missing ingredient to craft it first; the original recipe waits in a queue. */
public final class Microcrafting {
	/** What waits, what it waits for, and how much of that existed when the step began. */
	public record Step(RecipeCollection collection, RecipeDisplayId recipe, ItemStack name, List<ItemStack> need, int before) {}

	public record Found(RecipeCollection collection, RecipeDisplayId recipe) {}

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
	public static Found find(List<RecipeCollection> book, List<ItemStack> wanted, RecipeDisplayId not) {
		ContextMap context = SlotDisplayContext.fromLevel(Minecraft.getInstance().level);
		Found any = null;
		for (RecipeCollection c : book) for (RecipeDisplayEntry e : c.getSelectedRecipes(RecipeCollection.CraftableStatus.ANY)) {
			if (e.id().equals(not) || e.resultItems(context).stream().noneMatch(r -> wanted.stream().anyMatch(w -> ItemStack.isSameItem(r, w)))) continue;
			if (c.isCraftable(e.id())) return new Found(c, e.id());
			if (any == null) any = new Found(c, e.id());
		}
		return any;
	}

	public static void push(RecipeCollection c, RecipeDisplayId recipe, List<ItemStack> need) {
		int id = Minecraft.getInstance().player.containerMenu.containerId;
		if (menu != id) QUEUE.clear();
		menu = id;
		ItemStack name = ItemStack.EMPTY;
		for (RecipeDisplayEntry e : c.getRecipes()) if (e.id().equals(recipe)) for (ItemStack s : e.resultItems(SlotDisplayContext.fromLevel(Minecraft.getInstance().level))) name = s;
		if (QUEUE.size() < 16) QUEUE.push(new Step(c, recipe, name, List.copyOf(need), count(need)));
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

	static void draw(GuiGraphicsExtractor g, int x, int y) {
		if (QUEUE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		g.text(mc.font, Component.translatable("pseudoquark.crafting.next", QUEUE.peek().name.getHoverName()), x + 18, y - 11, -1);
		g.fakeItem(QUEUE.peek().name, x, y - 16);
	}
}
