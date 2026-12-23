package io.github.pseudoquark.hooks;

import io.github.pseudoquark.*;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;

/** Pathfinder's quills sold by cartographers and wandering traders. Trades are code in this version, not data. */
public final class Trades {
	private record Tier(int level, int cost, List<String> biomes) {}

	private static final List<Tier> TIERS = List.of(
		new Tier(2, 8, List.of("snowy_plains", "windswept_hills", "dark_forest", "desert", "savanna")),
		new Tier(3, 12, List.of("swamp", "old_growth_pine_taiga", "flower_forest", "jungle", "bamboo_jungle", "cherry_grove")),
		new Tier(4, 18, List.of("badlands", "mushroom_fields", "ice_spikes", "mangrove_swamp", "pale_garden", "eroded_badlands")));

	private Trades() {}

	private static ItemStack quill(String biome) {
		ItemStack s = new ItemStack(Content.item("pathfinder_quill"));
		s.set(PqItems.QUILL, new PqItems.Quill(ResourceLocation.withDefaultNamespace(biome), Optional.empty(), 0));
		return s;
	}

	/** Offers of a cartographer of that level. */
	public static List<VillagerTrades.ItemListing> cartographer(int level) {
		List<VillagerTrades.ItemListing> out = new ArrayList<>();
		for (Tier t : TIERS) if (t.level == level) for (String b : t.biomes)
			out.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, t.cost), Optional.of(new ItemCost(Items.COMPASS)), quill(b), 4, 10, 0.2F));
		return out;
	}

	public static List<VillagerTrades.ItemListing> wandering() {
		List<VillagerTrades.ItemListing> out = new ArrayList<>();
		for (Tier t : TIERS) for (String b : t.biomes) out.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, t.cost + 6), quill(b), 1, 1, 0));
		return out;
	}

	public static VillagerTrades.ItemListing[] join(AbstractVillager who, VillagerTrades.ItemListing[] pool) {
		if (!Features.on("pathfinder_maps")) return pool;
		List<VillagerTrades.ItemListing> more = List.of();
		if (who instanceof Villager v && v.getVillagerData().getProfession() == VillagerProfession.CARTOGRAPHER) more = cartographer(v.getVillagerData().getLevel());
		// the second group holds the special goods
		else if (who instanceof WanderingTrader && (pool == VillagerTrades.WANDERING_TRADER_TRADES.get(2) || pool == VillagerTrades.EXPERIMENTAL_WANDERING_TRADER_TRADES.get(1).getLeft())) more = wandering();
		if (more.isEmpty()) return pool;
		List<VillagerTrades.ItemListing> all = new ArrayList<>(Arrays.asList(pool));
		all.addAll(more);
		return all.toArray(VillagerTrades.ItemListing[]::new);
	}
}
