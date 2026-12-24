package io.github.pseudoquark;

import net.minecraft.network.chat.TranslatableComponent;
import io.github.pseudoquark.platform.Platform;
import com.google.gson.*;
import io.github.pseudoquark.block.*;
import io.github.pseudoquark.item.*;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;

/** Registers every entry of the generated manifest (tools/content.py is the single source of truth). */
public final class Content {
	public record Entry(String id, String feature, JsonObject json, Block block, Item item) {}

	public static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

	/** What is in them is decided in {@link #listed}. */
	public static final CreativeModeTab BUILDING = Platform.tab(PseudoQuark.id("building"), () -> new ItemStack(item("limestone_bricks"))), ITEMS = Platform.tab(PseudoQuark.id("items"), () -> new ItemStack(item("trowel")));

	private Content() {}

	public static Block block(String id) {
		return Objects.requireNonNull(ENTRIES.get(id), id).block();
	}

	public static Item item(String id) {
		return Objects.requireNonNull(ENTRIES.get(id), id).item();
	}

	public static List<Block> blocksOfType(String type) {
		return ENTRIES.values().stream().filter(e -> e.block() != null && e.json().get("type").getAsString().equals(type)).map(Entry::block).collect(Java8.toList());
	}

	/** Registers a sound of our own. */
	public static net.minecraft.sounds.SoundEvent sound(String id) {
		return Registry.register(Registry.SOUND_EVENT, PseudoQuark.id(id), new net.minecraft.sounds.SoundEvent(PseudoQuark.id(id)));
	}

	private static final Map<String, WoodType> WOOD = new HashMap<>();

	private static WoodType wood(JsonObject j) {
		return WOOD.computeIfAbsent(j.get("wood").getAsString(), k -> Platform.wood(PseudoQuark.id(k)));
	}

	private static Block ref(String id) {
		return Registry.BLOCK.get(new ResourceLocation(id));
	}

	/** Name of derived content, e.g. "Vertical %s" applied to the name of the source block. */
	public static Component derivedName(JsonObject j) {
		JsonArray n = j.getAsJsonArray("name");
		String src = n.get(1).getAsString();
		Component inner = src.contains(":") ? new TranslatableComponent(ref(src).getDescriptionId()) : new TranslatableComponent(src);
		return new TranslatableComponent("pseudoquark.derived." + n.get(0).getAsString(), inner);
	}

	private static Function<BlockBehaviour.Properties, Block> factory(String type, JsonObject j) {
		return switch (type) {
			case "cube" -> j.has("push") ? p -> new SimpleBlocks.Pushed(PushReaction.valueOf(j.get("push").getAsString()), p) : Block::new;
			case "pillar" -> RotatedPillarBlock::new;
			case "slab" -> SlabBlock::new;
			case "stairs" -> p -> new SimpleBlocks.Stairs(ref(j.get("base").getAsString()).defaultBlockState(), p);
			case "wall" -> WallBlock::new;
			case "vslab" -> VerticalSlabBlock::new;
			case "glass" -> GlassBlock::new;
			case "stained_glass" -> p -> new StainedGlassBlock(DyeColor.valueOf(j.get("color").getAsString().toUpperCase(Locale.ROOT)), p);
			case "pane" -> SimpleBlocks.Pane::new;
			case "fence" -> FenceBlock::new;
			case "fence_gate" -> FenceGateBlock::new;
			case "button" -> p -> new SimpleBlocks.TimedButton(j.has("wood"), j.get("ticks").getAsInt(), p);
			case "plate" -> p -> new SimpleBlocks.Plate(p);
			case "player_plate" -> SimpleBlocks.PlayerPlate::new;
			case "door" -> SimpleBlocks.Door::new;
			case "trapdoor" -> SimpleBlocks.Trapdoor::new;
			case "sign" -> p -> new StandingSignBlock(p, wood(j));
			case "wall_sign" -> p -> new WallSignBlock(p, wood(j));
			case "leaves" -> p -> new LeavesBlock(p);
			case "sapling" -> p -> new SimpleBlocks.Sapling(grower(j.get("tree").getAsString()), p);
			case "ladder" -> SimpleBlocks.FreeLadder::new;
			case "iron_ladder" -> SimpleBlocks.FreeLadder::new;
			case "chest" -> p -> new SimpleBlocks.Chest(p);
			case "furnace" -> SimpleBlocks.StoneFurnace::new;
			case "post" -> PostBlock::new;
			case "hollow" -> SimpleBlocks.HollowLog::new;
			case "leaf_carpet" -> SimpleBlocks.FlatCarpet::new;
			case "hedge" -> SimpleBlocks.Hedge::new;
			case "grate" -> SimpleBlocks.Grate::new;
			case "hpillar" -> SimpleBlocks.HorizontalPillar::new;
			case "hcarpet" -> SimpleBlocks.HorizontalCarpet::new;
			case "potted" -> p -> new FlowerPotBlock(ref(j.get("plant").getAsString()), p);
			case "corundum" -> p -> new CorundumBlock(true, p);
			case "waxed_corundum" -> p -> new CorundumBlock(false, p);
			case "cluster" -> p -> new SimpleBlocks.Cluster(p);
			case "crystal_lamp" -> p -> Platform.lamp(Integer.parseInt(j.get("rgb").getAsString(), 16), p);
			case "cut_vine" -> SimpleBlocks.CutVine::new;
			case "stool" -> StoolBlock::new;
			case "rope" -> RopeBlock::new;
			case "chute" -> ChuteBlock::new;
			case "ender_watcher" -> EnderWatcherBlock::new;
			case "trough" -> TroughBlock::new;
			case "gravisand" -> GravisandBlock::new;
			case "iron_rod" -> IronRodBlock::new;
			case "randomizer" -> RandomizerBlock::new;
			case "glow_mushroom" -> SimpleBlocks.GlowMushroom::new;
			case "monster_box" -> MonsterBoxBlock::new;
			case "chorus_plant" -> ChorusVegetationBlock::new;
			case "cloud" -> SimpleBlocks.Cloud::new;
			default -> throw new IllegalStateException("Unknown block type " + type);
		};
	}

	private static AbstractTreeGrower grower(String tree) {
		ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> key = ResourceKey.create(Registry.CONFIGURED_FEATURE_REGISTRY, PseudoQuark.id(tree + "_tree"));
		return new AbstractTreeGrower() {
			@Override
			protected net.minecraft.world.level.levelgen.feature.ConfiguredFeature<net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration, ?> getConfiguredFeature(java.util.Random random, boolean bees) {
				return null;
			}

			/** Vanilla only grows what is registered in code; ours are data files. */
			@Override
			public boolean growTree(net.minecraft.server.level.ServerLevel l, net.minecraft.world.level.chunk.ChunkGenerator generator, BlockPos pos, BlockState sapling, java.util.Random random) {
				l.setBlock(pos, l.getFluidState(pos).createLegacyBlock(), 4);
				// a copy that starts where the sapling stands; the one in the registry looks for the surface
				var tree = ((net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) l.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).getOrThrow(key).config).withDecorators(Java8.list());
				tree.setFromSapling();
				if (net.minecraft.world.level.levelgen.feature.Feature.TREE.place(l, generator, random, pos, tree)) return true;
				l.setBlock(pos, sapling, 4);
				return false;
			}
		};
	}

	private static BlockBehaviour.Properties properties(String type, JsonObject j) {
		Block copy = ref(j.get("copy").getAsString());
		BlockBehaviour.Properties p = Platform.properties(copy, j.has("tool") ? j.get("tool").getAsString() : null, j.has("level") ? j.get("level").getAsInt() : 0);
		p.drops = null; // the block's own table, not the one of the copied block
		if (j.has("light")) {
			int l = j.get("light").getAsInt();
			p.lightLevel(s -> l);
		}
		if (j.has("hard")) p.strength(j.getAsJsonArray("hard").get(0).getAsFloat(), j.getAsJsonArray("hard").get(1).getAsFloat());
		switch (type) {
			case "post", "hollow", "hedge", "chute", "trough", "iron_rod", "grate", "iron_ladder", "pane", "cluster", "chest", "stool", "randomizer", "monster_box" -> p.noOcclusion();
			case "leaf_carpet" -> p.noOcclusion().noCollission().instabreak();
			case "hcarpet" -> p.noOcclusion();
			case "rope" -> p.noOcclusion().noCollission();
			case "corundum" -> p.noOcclusion().randomTicks().requiresCorrectToolForDrops().strength(0.8F, 0.8F);
			case "waxed_corundum" -> p.noOcclusion().requiresCorrectToolForDrops().strength(0.8F, 0.8F);
			case "ender_watcher" -> p.lightLevel(s -> s.getValue(BlockStateProperties.POWER) > 0 ? 3 : 0);
			case "stairs", "slab", "wall", "vslab" -> {
				if (j.get("copy").getAsString().contains("lamp")) p.lightLevel(s -> 0);
			}
			case "chorus_plant" -> p.randomTicks().noCollission();
			case "cloud" -> {
				p.noOcclusion().noCollission().instabreak().noDrops();
				p.material = SimpleBlocks.CLOUD;
			}
			case "glow_mushroom" -> p.randomTicks();
			default -> {
			}
		}
		if (type.equals("fence_gate") && !j.has("wood")) p.requiresCorrectToolForDrops();
		return p;
	}

	private static void register(JsonObject j) {
		String id = j.get("id").getAsString(), type = j.get("type").getAsString(), feature = j.get("feature").getAsString();
		Block block = null;
		Item item = null;
		if (!j.has("item")) {
			block = Registry.register(Registry.BLOCK, PseudoQuark.id(id), factory(type, j).apply(properties(type, j)));
			if (j.has("flammable") && j.get("flammable").isJsonArray())
				Platform.flammable(block, j.getAsJsonArray("flammable").get(0).getAsInt(), j.getAsJsonArray("flammable").get(1).getAsInt());
		}
		if (!j.has("noitem")) {
			Item.Properties p = new Item.Properties().tab(building(feature, block != null) ? BUILDING : ITEMS);
			if (block != null) {
				if (id.equals("nether_wart_sack")) p.craftRemainder(Items.LEATHER);
				item = j.has("wall") ? PqItems.sign(type, block, block(j.get("wall").getAsString()), p) : new PqBlockItem(block, p, j.has("name") ? j : null);
				((BlockItem) item).registerBlocks(Item.BY_BLOCK, item);
			} else {
				item = PqItems.create(type, j, p);
			}
			Registry.register(Registry.ITEM, PseudoQuark.id(id), item);
		}
		ENTRIES.put(id, new Entry(id, feature, j, block, item));
	}

	public static void init() {
		for (JsonElement e : Features.readResource("pseudoquark_manifest.json")) register(e.getAsJsonObject());
		PqBlockEntities.init();
	}

	private static boolean building(String feature, boolean block) {
		String c = Features.get(feature).category;
		return c.equals("building") || block && c.equals("world");
	}

	/** Items of a feature that is switched off, or that mean nothing without data, stay out of the creative tabs and the search. */
	public static boolean listed(Item item) {
		ResourceLocation id = Registry.ITEM.getKey(item);
		if (!id.getNamespace().equals(PseudoQuark.ID)) return true;
		Entry e = ENTRIES.get(id.getPath());
		return e != null && Features.on(e.feature()) && !(item instanceof PqItems.Hidden);
	}
}
