package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.platform.BiomeRule;
import io.github.pseudoquark.world.WorldHooks;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.Vec3;

/** What every mod loader does in its own way. */
public class LoaderTests {
	@GameTest
	public void axeStripsOwnLogs(GameTestHelper h) {
		var p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		BlockPos at = new BlockPos(2, 1, 2);
		for (String wood : List.of("ashen", "azalea", "trumpet")) {
			h.setBlock(at, Content.block(wood + "_log"));
			h.placeAt(p, p.getMainHandItem(), at.below(), Direction.UP);
			h.assertBlockPresent(Content.block("stripped_" + wood + "_log"), at);
		}
		h.succeed();
	}

	@GameTest
	public void hoeHarvestsAround(GameTestHelper h) {
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.setGameMode(GameType.SURVIVAL);
		p.setPos(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
		p.getInventory().clearContent();
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
		for (BlockPos b : BlockPos.betweenClosed(1, 1, 1, 3, 1, 3)) {
			h.setBlock(b, Blocks.GRASS_BLOCK);
			h.setBlock(b.above(), Blocks.SHORT_GRASS);
		}
		p.gameMode.destroyBlock(h.absolutePos(new BlockPos(2, 2, 2)));
		for (BlockPos b : BlockPos.betweenClosed(1, 2, 1, 3, 2, 3)) h.assertBlockPresent(Blocks.AIR, b);
		h.getLevel().getServer().getPlayerList().remove(p);
		h.succeed();
	}

	private static boolean anvilTakes(GameTestHelper h, Item tool, Holder<net.minecraft.world.item.enchantment.Enchantment> e) {
		AnvilMenu m = new AnvilMenu(0, h.makeMockPlayer(GameType.SURVIVAL).getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))));
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		book.enchant(e, 1);
		m.getSlot(0).set(new ItemStack(tool));
		m.getSlot(1).set(book);
		return EnchantmentHelper.getItemEnchantmentLevel(e, m.getSlot(2).getItem()) == 1;
	}

	@GameTest
	public void pickarangTakesPiercing(GameTestHelper h) {
		var piercing = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PIERCING);
		h.assertTrue(anvilTakes(h, Content.item("pickarang"), piercing), "pickarang takes piercing");
		h.assertTrue(!anvilTakes(h, Items.DIAMOND_PICKAXE, piercing), "other tools do not");
		h.succeed();
	}

	@GameTest
	public void defaultComponentsAreSet(GameTestHelper h) {
		h.assertTrue(h.getLevel().fuelValues().burnDuration(new ItemStack(Items.TORCH)) == 400, "torches burn");
		h.assertTrue(h.getLevel().fuelValues().burnDuration(new ItemStack(Content.item("charcoal_block"))) == 16000, "charcoal blocks burn");
		h.setBlock(2, 1, 2, net.minecraft.world.level.block.Blocks.COMPOSTER);
		var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
		ItemStack flesh = new ItemStack(Items.ROTTEN_FLESH);
		net.minecraft.world.level.block.ComposterBlock.insertItem(h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL), h.getLevel().getBlockState(at), h.getLevel(), flesh, at);
		h.assertTrue(flesh.isEmpty() && h.getLevel().getBlockState(at).getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL) == 1, "rotten flesh composts");
		var hopper = ((net.minecraft.world.WorldlyContainerHolder) net.minecraft.world.level.block.Blocks.COMPOSTER).getContainer(h.getLevel().getBlockState(at), h.getLevel(), at);
		h.assertTrue(hopper.canPlaceItemThroughFace(0, new ItemStack(Items.ROTTEN_FLESH), net.minecraft.core.Direction.UP), "hoppers feed it too");
		h.succeed();
	}

	private static Set<Item> roll(GameTestHelper h, String table, int times) {
		var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(table));
		LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(key);
		var sniffer = h.spawnWithNoFreeWill(EntityTypes.SNIFFER, 2, 2, 2);
		LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, sniffer.position()).withParameter(LootContextParams.THIS_ENTITY, sniffer).create(LootContextParamSets.GIFT);
		Set<Item> out = new HashSet<>();
		for (int i = 0; i < times; i++) t.getRandomItems(params, i + 1).forEach(s -> out.add(s.getItem()));
		sniffer.discard();
		return out;
	}

	@GameTest
	public void lootIsExtended(GameTestHelper h) {
		Set<Item> dug = roll(h, "gameplay/sniffer_digging", 200);
		h.assertTrue(dug.contains(Content.item("ashen_sapling")) && dug.contains(Items.TORCHFLOWER_SEEDS), "sniffers find " + dug);
		Set<Item> chest = roll(h, "chests/stronghold_library", 400);
		h.assertTrue(chest.stream().anyMatch(i -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(PseudoQuark.ID)), "library holds " + chest);
		h.succeed();
	}

	@GameTest
	public void generatorsReachTheirBiomes(GameTestHelper h) {
		var access = h.getLevel().registryAccess();
		var placed = access.lookupOrThrow(Registries.PLACED_FEATURE);
		int found = 0;
		for (BiomeRule r : WorldHooks.RULES) {
			boolean any = false;
			for (Holder<Biome> b : access.lookupOrThrow(Registries.BIOME).listElements().toList()) {
				if (!r.where().test(b)) continue;
				any = true;
				var steps = b.value().getGenerationSettings().features();
				h.assertTrue(steps.size() > r.step().ordinal() && steps.get(r.step().ordinal()).contains(placed.getOrThrow(r.placed())), r.placed().identifier() + " in " + b.getRegisteredName());
			}
			h.assertTrue(any, r.placed().identifier() + " has a biome");
			found++;
		}
		h.assertTrue(found > 20, "rules are loaded");
		h.succeed();
	}

	@GameTest
	public void recipesFollowTheSwitches(GameTestHelper h) {
		long own = h.getLevel().getServer().getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals(PseudoQuark.ID)).count();
		h.assertTrue(own > 1000, "only " + own + " recipes");
		h.succeed();
	}

	/** Blocks that only drop for the right tool must have one; copies of our own blocks once had none. */
	@GameTest
	public void everyBlockHasATool(GameTestHelper h) {
		List<ItemStack> best = List.of(new ItemStack(Items.NETHERITE_PICKAXE), new ItemStack(Items.NETHERITE_AXE), new ItemStack(Items.NETHERITE_SHOVEL), new ItemStack(Items.NETHERITE_HOE), new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.SHEARS));
		String bad = Content.ENTRIES.values().stream().filter(e -> e.block() != null && e.block().defaultBlockState().requiresCorrectToolForDrops() && best.stream().noneMatch(t -> t.isCorrectToolForDrops(e.block().defaultBlockState()))).map(Content.Entry::id).collect(java.util.stream.Collectors.joining(" "));
		h.assertTrue(bad.isEmpty(), "no tool gets drops from " + bad);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.setGameMode(GameType.SURVIVAL);
		BlockPos at = new BlockPos(2, 1, 2);
		for (String b : List.of("rotten_flesh_block", "feather_sack", "flint_block", "paper_bundle", "limestone_slab", "limestone_wall", "limestone_brick_stairs", "limestone_vertical_slab")) {
			h.setBlock(at, Content.block(b));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
			p.gameMode.destroyBlock(h.absolutePos(at));
			var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(at)).inflate(1), i -> i.getItem().getItem() == Content.item(b));
			h.assertTrue(!drops.isEmpty(), "a wooden pickaxe gets nothing from " + b);
			drops.forEach(net.minecraft.world.entity.Entity::discard);
		}
		h.getLevel().getServer().getPlayerList().remove(p);
		h.succeed();
	}

	/** Nine nether warts belong to vanilla; the sack once had the same recipe and could not be made. */
	@GameTest
	public void netherWartSack(GameTestHelper h) {
		ItemStack wart = new ItemStack(Items.NETHER_WART), sack = new ItemStack(Content.item("nether_wart_sack"));
		craft(h, wart, wart, new ItemStack(Items.NETHER_WART_BLOCK), ItemStack.EMPTY);
		craft(h, wart, new ItemStack(Items.LEATHER), sack, ItemStack.EMPTY);
		craft(h, ItemStack.EMPTY, sack, new ItemStack(Items.NETHER_WART, 8), new ItemStack(Items.LEATHER));
		String[][] nine = {{"rotten_flesh", "rotten_flesh_block"}, {"feather", "feather_sack"}, {"flint", "flint_block"}, {"paper", "paper_bundle"}};
		for (String[] n : nine) {
			ItemStack one = stack("minecraft:" + n[0]), block = stack("pseudoquark:" + n[1]), all = one.copy();
			all.setCount(9);
			craft(h, one, one, block, ItemStack.EMPTY);
			craft(h, ItemStack.EMPTY, block, all, ItemStack.EMPTY);
		}
		h.succeed();
	}

	private static void craft(GameTestHelper h, ItemStack around, ItemStack middle, ItemStack result, ItemStack left) {
		var in = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.stream.IntStream.range(0, 9).mapToObj(i -> i == 4 ? middle : around.copy()).toList());
		var r = h.getLevel().getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, in, h.getLevel()).orElseThrow().value();
		ItemStack out = r.assemble(in);
		h.assertTrue(out.getItem() == result.getItem() && out.getCount() == result.getCount(), "crafted " + out + " instead of " + result);
		var rest = r.getRemainingItems(in);
		h.assertTrue(rest.stream().filter(i -> !i.isEmpty()).count() == (left.isEmpty() ? 0 : 1) && rest.stream().allMatch(i -> i.isEmpty() || i.getItem() == left.getItem()), "left over: " + rest);
	}

	/** Lays out every crafting recipe, vanilla's too, and looks whether its own result comes out. */
	@GameTest
	public void everyRecipeCanBeCrafted(GameTestHelper h) {
		var recipes = h.getLevel().getServer().getRecipeManager();
		Set<String> general = Set.of("minecraft:chest", "minecraft:bookshelf", "minecraft:furnace", "pseudoquark:dirty_glass");
		StringBuilder bad = new StringBuilder();
		int n = 0;
		for (var r : recipes.getRecipes()) {
			if (!(r.value() instanceof CraftingRecipe c) || c.isSpecial() || general.contains(r.id().identifier().toString())) continue;
			ItemStack[] g = new ItemStack[9];
			Arrays.fill(g, ItemStack.EMPTY);
			if (c instanceof ShapedRecipe s) {
				var l = s.getIngredients();
				for (int i = 0; i < l.size(); i++) if (l.get(i).isPresent()) g[i / s.getWidth() * 3 + i % s.getWidth()] = new ItemStack(l.get(i).get().items().findFirst().orElseThrow().value());
			} else if (c instanceof ShapelessRecipe s) {
				var l = s.placementInfo().ingredients();
				for (int i = 0; i < l.size(); i++) g[i] = new ItemStack(l.get(i).items().findFirst().orElseThrow().value());
			} else continue;
			var in = CraftingInput.of(3, 3, List.of(g));
			ItemStack own = c.assemble(in);
			var first = recipes.getRecipeFor(RecipeType.CRAFTING, in, h.getLevel());
			ItemStack out = first.isPresent() ? first.get().value().assemble(in) : ItemStack.EMPTY;
			if (own.isEmpty()) continue;
			n++;
			if (out.getItem() != own.getItem()) bad.append(' ').append(r.id().identifier()).append("->").append(out);
		}
		h.assertTrue(n > 1200, "only " + n + " recipes");
		h.assertTrue(bad.length() == 0, "cannot be crafted:" + bad);
		h.succeed();
	}

	/** Mixed wood, stone or shards still make the general thing. */
	@GameTest
	public void specificRecipesGoFirst(GameTestHelper h) {
		String[][] rows = {{"minecraft:oak_planks", "minecraft:oak_planks", "pseudoquark:oak_chest"}, {"minecraft:oak_planks", "minecraft:birch_planks", "minecraft:chest"}, {"minecraft:blackstone", "minecraft:blackstone", "pseudoquark:blackstone_furnace"}, {"minecraft:blackstone", "minecraft:cobblestone", "minecraft:furnace"}};
		for (String[] row : rows) ring(h, stack(row[0]), stack(row[1]), stack(row[2]));
		h.succeed();
	}

	private static ItemStack stack(String id) {
		return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)));
	}

	private static void ring(GameTestHelper h, ItemStack a, ItemStack b, ItemStack result) {
		var in = CraftingInput.of(3, 3, java.util.stream.IntStream.range(0, 9).mapToObj(i -> i == 4 ? ItemStack.EMPTY : i == 0 ? b.copy() : a.copy()).toList());
		ItemStack out = h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel()).get().value().assemble(in);
		h.assertTrue(out.getItem() == result.getItem(), "crafted " + out + " instead of " + result);
	}
}
