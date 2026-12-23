package io.github.pseudoquark;

import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

public final class PseudoQuark {
	public static final String ID = "pseudoquark";
	public static final Logger LOG = LogManager.getLogger("PseudoQuark");

	private PseudoQuark() {}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(ID, path);
	}

	/** Data files carry {"feature": "<id>", "option": "<optional switch>"}; every loader wraps this in its own condition type. */
	public static boolean enabled(String feature, java.util.Optional<String> option) {
		return Features.on(feature) && (!option.isPresent() || Features.opt(feature, option.get()) != 0);
	}

	/** Registers all content and handlers. The registries must be open. */
	public static void init() {
		io.github.pseudoquark.entity.PqEntities.init();
		Content.init();
		io.github.pseudoquark.item.PqRecipes.init();
		io.github.pseudoquark.hooks.BuildingHooks.init();
		io.github.pseudoquark.hooks.TweakHooks.init();
		io.github.pseudoquark.hooks.ToolHooks.init();
		io.github.pseudoquark.hooks.Inventories.init();
		io.github.pseudoquark.world.WorldHooks.init();
	}
}
