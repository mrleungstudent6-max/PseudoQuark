package io.github.pseudoquark.hooks;

import io.github.pseudoquark.PseudoQuark;
import java.util.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Which recipe counts when several take the same items. */
public final class Recipes {
	/** These accept any wood, stone or shard; a recipe of ours for exactly the given ones goes first. */
	private static final Set<String> GENERAL = Set.of("minecraft:chest", "minecraft:bookshelf", "minecraft:furnace", PseudoQuark.ID + ":dirty_glass");

	private Recipes() {}

	public static Optional<?> specific(Optional<?> found, Collection<RecipeHolder<?>> all, CraftingInput in, Level level) {
		if (!found.isPresent() || !GENERAL.contains(((RecipeHolder<?>) found.get()).id().identifier().toString())) return found;
		for (RecipeHolder<?> r : all) {
			String id = r.id().identifier().toString();
			if (!id.startsWith(PseudoQuark.ID + ":") || GENERAL.contains(id)) continue;
			if (r.value() instanceof CraftingRecipe c && c.matches(in, level)) return Optional.of(r);
		}
		return found;
	}
}
