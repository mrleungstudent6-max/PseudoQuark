package io.github.pseudoquark;

import io.github.pseudoquark.platform.Platform;
import com.google.gson.*;
import io.github.pseudoquark.block.*;
import io.github.pseudoquark.item.*;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;

/** Registers every entry of the generated manifest (tools/content.py is the single source of truth). */
public final class Content {
	public record Entry(String id, String feature, JsonObject json, Block block, Item item) {}

	public static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
	private static final Map<String, WoodType> WOOD = new HashMap<>();

	private Content() {}

	public static Block block(String id) {
		return Objects.requireNonNull(ENTRIES.get(id), id).block();
	}

	public static Item item(String id) {
		return Objects.requireNonNull(ENTRIES.get(id), id).item();
	}

	public static List<Block> blocksOfType(String type) {
		return ENTRIES.values().stream().filter(e -> e.block() != null && e.json().get("type").getAsString().equals(type)).map(Entry::block).toList();
	}

	/** Registers a sound of our own. */
	public static net.minecraft.sounds.SoundEvent sound(String id) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, PseudoQuark.id(id), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(PseudoQuark.id(id)));
	}

	private static Block ref(String id) {
		return BuiltInRegistries.BLOCK.get(new ResourceLocation(id));
	}

	private static WoodType wood(JsonObject j) {
		if (!j.has("wood")) return WoodType.OAK;
		return WOOD.computeIfAbsent(j.get("wood").getAsString(), k -> Platform.wood(PseudoQuark.id(k)));
	}

	/** Name of derived content, e.g. "Vertical %s" applied to the name of the source block. */
	public static Component derivedName(JsonObject j) {
		JsonArray n = j.getAsJsonArray("name");
		String src = n.get(1).getAsString();
		Component inner = src.contains(":") ? ref(src).getName() : Component.translatable(src);
		return Component.translatable("pseudoquark.derived." + n.get(0).getAsString(), inner);
	}

	private static Function<BlockBehaviour.Properties, Block> factory(String type, JsonObject j) {
		return switch (type) {
			case "cube" -> Block::new;
			case "pillar" -> RotatedPillarBlock::new;
			case "slab" -> SlabBlock::new;
			case "stairs" -> p -> new StairBlock(ref(j.get("base").getAsString()).defaultBlockState(), p);
			case "wall" -> WallBlock::new;
			case "vslab" -> VerticalSlabBlock::new;
			case "glass" -> GlassBlock::new;
			case "stained_glass" -> p -> new StainedGlassBlock(DyeColor.valueOf(j.get("color").getAsString().toUpperCase(Locale.ROOT)), p);
			case "pane" -> IronBarsBlock::new;
			case "fence" -> FenceBlock::new;
			case "fence_gate" -> p -> new FenceGateBlock(p, wood(j));
			case "button" -> p -> new ButtonBlock(p, j.has("wood") ? wood(j).setType() : BlockSetType.STONE, j.get("ticks").getAsInt(), j.has("wood"));
			case "plate" -> p -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, p, wood(j).setType());
			case "player_plate" -> SimpleBlocks.PlayerPlate::new;
			case "door" -> p -> new DoorBlock(p, wood(j).setType());
			case "trapdoor" -> p -> new TrapDoorBlock(p, wood(j).setType());
			case "sign" -> p -> new StandingSignBlock(p, wood(j));
			case "wall_sign" -> p -> new WallSignBlock(p, wood(j));
			case "hanging_sign" -> p -> new CeilingHangingSignBlock(p, wood(j));
			case "wall_hanging_sign" -> p -> new WallHangingSignBlock(p, wood(j));
			case "leaves" -> p -> new LeavesBlock(p);
			case "sapling" -> p -> new SaplingBlock(grower(j.get("tree").getAsString()), p);
			case "ladder" -> SimpleBlocks.FreeLadder::new;
			case "iron_ladder" -> SimpleBlocks.FreeLadder::new;
			case "chest" -> p -> new ChestBlock(p, () -> BlockEntityType.CHEST);
			case "furnace" -> SimpleBlocks.StoneFurnace::new;
			case "post" -> PostBlock::new;
			case "hollow" -> SimpleBlocks.HollowLog::new;
			case "leaf_carpet" -> CarpetBlock::new;
			case "hedge" -> SimpleBlocks.Hedge::new;
			case "grate" -> SimpleBlocks.Grate::new;
			case "hpillar" -> SimpleBlocks.HorizontalPillar::new;
			case "hcarpet" -> SimpleBlocks.HorizontalCarpet::new;
			case "potted" -> p -> new FlowerPotBlock(ref(j.get("plant").getAsString()), p);
			case "corundum" -> p -> new CorundumBlock(true, p);
			case "waxed_corundum" -> p -> new CorundumBlock(false, p);
			case "cluster" -> p -> new AmethystClusterBlock(7, 3, p);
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
		ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> key = ResourceKey.create(Registries.CONFIGURED_FEATURE, PseudoQuark.id(tree + "_tree"));
		return new AbstractTreeGrower() {
			@Override
			protected ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> getConfiguredFeature(net.minecraft.util.RandomSource random, boolean bees) {
				return key;
			}
		};
	}

	private static BlockBehaviour.Properties properties(String type, JsonObject j) {
		Block copy = ref(j.get("copy").getAsString());
		BlockBehaviour.Properties p = BlockBehaviour.Properties.copy(copy);
		p.drops = null; // the block's own table, not the one of the copied block
		if (j.has("light")) {
			int l = j.get("light").getAsInt();
			p.lightLevel(s -> l);
		}
		if (j.has("hard")) p.strength(j.getAsJsonArray("hard").get(0).getAsFloat(), j.getAsJsonArray("hard").get(1).getAsFloat());
		if (j.has("push")) p.pushReaction(PushReaction.valueOf(j.get("push").getAsString()));
		switch (type) {
			case "post", "hollow", "hedge", "chute", "trough", "iron_rod", "grate", "iron_ladder", "pane", "cluster", "chest", "stool", "randomizer", "monster_box" -> p.noOcclusion();
			case "leaf_carpet" -> p.noOcclusion().noCollission().instabreak().pushReaction(PushReaction.DESTROY);
			case "hcarpet" -> p.noOcclusion();
			case "rope" -> p.noOcclusion().noCollission().pushReaction(PushReaction.DESTROY);
			case "corundum" -> p.noOcclusion().randomTicks().requiresCorrectToolForDrops().strength(0.8F, 0.8F);
			case "waxed_corundum" -> p.noOcclusion().requiresCorrectToolForDrops().strength(0.8F, 0.8F);
			case "ender_watcher" -> p.lightLevel(s -> s.getValue(BlockStateProperties.POWER) > 0 ? 3 : 0);
			case "stairs", "slab", "wall", "vslab" -> {
				if (j.get("copy").getAsString().contains("lamp")) p.lightLevel(s -> 0);
			}
			case "chorus_plant" -> p.randomTicks().noCollission();
			case "cloud" -> p.noOcclusion().noCollission().instabreak().noLootTable().replaceable();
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
			ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, PseudoQuark.id(id));
			block = Registry.register(BuiltInRegistries.BLOCK, key, factory(type, j).apply(properties(type, j)));
			if (j.has("flammable") && j.get("flammable").isJsonArray())
				Platform.flammable(block, j.getAsJsonArray("flammable").get(0).getAsInt(), j.getAsJsonArray("flammable").get(1).getAsInt());
		}
		if (!j.has("noitem")) {
			ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, PseudoQuark.id(id));
			Item.Properties p = new Item.Properties();
			if (block != null) {
				if (id.equals("nether_wart_sack")) p.craftRemainder(Items.LEATHER);
				item = j.has("wall") ? PqItems.sign(type, block, block(j.get("wall").getAsString()), p) : new PqBlockItem(block, p, j.has("name") ? j : null);
				((BlockItem) item).registerBlocks(Item.BY_BLOCK, item);
			} else {
				item = PqItems.create(type, j, p);
			}
			Registry.register(BuiltInRegistries.ITEM, key, item);
		}
		ENTRIES.put(id, new Entry(id, feature, j, block, item));
	}

	public static void init() {
		for (JsonElement e : Features.readResource("pseudoquark_manifest.json")) register(e.getAsJsonObject());
		PqBlockEntities.init();
		tab("building", "limestone_bricks", true);
		tab("items", "trowel", false);
	}

	private static void tab(String name, String icon, boolean building) {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, PseudoQuark.id(name), Platform.tab().title(Component.translatable("itemGroup.pseudoquark." + name))
			.icon(() -> new ItemStack(item(icon))).displayItems((params, out) -> {
				for (Entry e : ENTRIES.values()) {
					boolean isBuilding = Features.get(e.feature()).category.equals("building") || e.block() != null && Features.get(e.feature()).category.equals("world");
					if (e.item() != null && isBuilding == building && Features.on(e.feature()) && !(e.item() instanceof PqItems.Hidden)) PqItems.addToTab(e.item(), out);
				}
			}).build());
	}
}
