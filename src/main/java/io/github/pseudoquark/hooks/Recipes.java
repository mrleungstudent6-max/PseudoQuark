package io.github.pseudoquark.hooks;

import io.github.pseudoquark.PseudoQuark;
import java.util.*;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Which recipe counts when several take the same items. */
public final class Recipes {
	/** These accept any wood, stone or shard; a recipe of ours for exactly the given ones goes first. */
	private static final Set<String> GENERAL = new HashSet<>(Arrays.asList("minecraft:chest", "minecraft:bookshelf", "minecraft:furnace", PseudoQuark.ID + ":dirty_glass"));

	private Recipes() {}

	public static Optional<?> specific(Optional<?> found, Collection<Recipe<?>> all, CraftingContainer in, Level level) {
		if (!found.isPresent() || !GENERAL.contains(((Recipe<?>) found.get()).getId().toString())) return found;
		for (Recipe<?> r : all) {
			String id = r.getId().toString();
			if (!id.startsWith(PseudoQuark.ID + ":") || GENERAL.contains(id)) continue;
			if (r instanceof CraftingRecipe c && c.matches(in, level)) return Optional.of(r);
		}
		return found;
	}
}
