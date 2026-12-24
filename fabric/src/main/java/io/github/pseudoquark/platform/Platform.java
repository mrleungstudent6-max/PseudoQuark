package io.github.pseudoquark.platform;

import io.github.pseudoquark.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.structure.v1.FabricStructureBuilder;
import net.fabricmc.fabric.api.tool.attribute.v1.FabricToolTags;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
import net.minecraft.world.level.block.state.properties.*;

/** Fabric's side of everything vanilla has no common way for. */
public final class Platform {
	private static final String KEY = "fabric:attachments";

	private Platform() {}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	/** Entities keep the values themselves; EntityDataMixin saves them. */
	public interface Data {
		Map<Attach<?>, Object> pseudoquark$data();
	}

	/** The same place and form in which Fabric's API saves them from 1.20 on, so an upgraded world keeps them. */
	public static void save(Entity e, CompoundTag to) {
		Map<Attach<?>, Object> data = ((Data) e).pseudoquark$data();
		if (data.isEmpty()) return;
		CompoundTag out = to.getCompound(KEY);
		data.forEach((a, v) -> put(out, a, v));
		to.put(KEY, out);
	}

	@SuppressWarnings("unchecked")
	private static <T> void put(CompoundTag out, Attach<T> a, Object v) {
		a.codec().encodeStart(NbtOps.INSTANCE, (T) v).resultOrPartial(PseudoQuark.LOG::error).ifPresent(t -> out.put(PseudoQuark.id(a.id()).toString(), t));
	}

	public static void load(Entity e, CompoundTag from) {
		Map<Attach<?>, Object> data = ((Data) e).pseudoquark$data();
		data.clear();
		CompoundTag in = from.getCompound(KEY);
		for (Attach<?> a : PqAttachments.ALL) {
			Tag t = in.get(PseudoQuark.id(a.id()).toString());
			if (t != null) a.codec().parse(NbtOps.INSTANCE, t).resultOrPartial(PseudoQuark.LOG::error).ifPresent(v -> data.put(a, v));
		}
	}

	/** A player who respawns or leaves the End gets a new entity. */
	static void copy(ServerPlayer from, ServerPlayer to, boolean alive) {
		((Data) from).pseudoquark$data().forEach((a, v) -> {
			if (alive || a.keepOnDeath()) ((Data) to).pseudoquark$data().put(a, v);
		});
	}

	@SuppressWarnings("unchecked")
	static <T> T getData(Entity e, Attach<T> a) {
		return (T) ((Data) e).pseudoquark$data().get(a);
	}

	static <T> void setData(Entity e, Attach<T> a, T v) {
		if (v == null) ((Data) e).pseudoquark$data().remove(a);
		else ((Data) e).pseudoquark$data().put(a, v);
		if (a.sync() && !e.level.isClientSide()) tracking(e).forEach(p -> send(p, Net.FrameColor.of(e)));
	}

	public static void send(ServerPlayer p, Net.Message m) {
		if (!ServerPlayNetworking.canSend(p, m.channel())) return;
		FriendlyByteBuf b = PacketByteBufs.create();
		m.write(b);
		ServerPlayNetworking.send(p, m.channel(), b);
	}

	/** Players who can see the entity, without the entity itself. */
	public static Collection<ServerPlayer> tracking(Entity e) {
		return PlayerLookup.tracking(e);
	}

	public static CreativeModeTab tab(ResourceLocation id, Supplier<ItemStack> icon) {
		return FabricItemGroupBuilder.build(id, icon);
	}

	public static void flammable(Block b, int ignite, int burn) {
		FlammableBlockRegistry.getDefaultInstance().add(b, ignite, burn);
	}

	/** A lamp whose own colour also reaches the beacon's beam. */
	public static io.github.pseudoquark.block.SimpleBlocks.CrystalLamp lamp(int rgb, net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
		return new io.github.pseudoquark.block.SimpleBlocks.CrystalLamp(rgb, p);
	}

	/** This version has no tags that tell which tool breaks a block. */
	public static BlockBehaviour.Properties properties(Block copy, String tool, int level) {
		FabricBlockSettings s = FabricBlockSettings.copyOf(copy);
		return tool == null ? s : s.breakByTool(switch (tool) {
			case "pickaxe" -> FabricToolTags.PICKAXES;
			case "axe" -> FabricToolTags.AXES;
			case "shovel" -> FabricToolTags.SHOVELS;
			case "hoe" -> FabricToolTags.HOES;
			default -> throw new IllegalStateException("Unknown tool " + tool);
		}, level);
	}

	/** A flat world that is loaded asks for every structure by name, so there has to be one for it. */
	public static <C extends net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration> void structure(ResourceLocation id, StructureFeature<C> s, C config, int spacing, int separation, int salt) {
		FabricStructureBuilder.create(id, s).step(GenerationStep.Decoration.UNDERGROUND_STRUCTURES).defaultConfig(spacing, separation, salt).superflatFeature(config).register();
	}

	public static void strippable(Block from, Block to) {
		if (!(AxeItem.STRIPABLES instanceof HashMap)) AxeItem.STRIPABLES = new HashMap<>(AxeItem.STRIPABLES);
		AxeItem.STRIPABLES.put(from, to);
	}

	public static void addValid(BlockEntityType<?> type, Block b) {
		if (!(type.validBlocks instanceof java.util.HashSet)) type.validBlocks = new java.util.HashSet<>(type.validBlocks);
		type.validBlocks.add(b);
	}

	public static net.minecraft.world.level.block.state.properties.WoodType wood(ResourceLocation id) {
		return net.minecraft.world.level.block.state.properties.WoodType.register(new net.minecraft.world.level.block.state.properties.WoodType(id.toString()));
	}

	/** Slime, honey and whatever the loader counts as such. */
	public static boolean sticky(BlockState b) {
		return b.is(Blocks.SLIME_BLOCK) || b.is(Blocks.HONEY_BLOCK);
	}
}
