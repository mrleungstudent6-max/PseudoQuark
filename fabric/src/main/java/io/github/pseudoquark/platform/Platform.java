package io.github.pseudoquark.platform;

import io.github.pseudoquark.*;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.block.type.*;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Fabric's side of everything vanilla has no common way for. */
public final class Platform {
	private static final Map<Attach<?>, AttachmentType<?>> DATA = new HashMap<>();

	private Platform() {}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	private static <T> void register(Attach<T> a) {
		AttachmentRegistry.Builder<T> b = AttachmentRegistry.<T>builder().persistent(a.codec());
		if (a.keepOnDeath()) b.copyOnDeath();
		DATA.put(a, b.buildAndRegister(PseudoQuark.id(a.id())));
	}

	static void registerData() {
		PqAttachments.ALL.forEach(Platform::register);
	}

	@SuppressWarnings("unchecked")
	static <T> T getData(Entity e, Attach<T> a) {
		return e.getAttached((AttachmentType<T>) DATA.get(a));
	}

	@SuppressWarnings("unchecked")
	static <T> void setData(Entity e, Attach<T> a, T v) {
		e.setAttached((AttachmentType<T>) DATA.get(a), v);
		if (a.sync() && !e.level().isClientSide()) tracking(e).forEach(p -> send(p, Net.FrameColor.of(e)));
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

	public static CreativeModeTab.Builder tab() {
		return FabricItemGroup.builder();
	}

	public static void flammable(Block b, int ignite, int burn) {
		FlammableBlockRegistry.getDefaultInstance().add(b, ignite, burn);
	}

	/** A lamp whose own colour also reaches the beacon's beam. */
	public static io.github.pseudoquark.block.SimpleBlocks.CrystalLamp lamp(int rgb, net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
		return new io.github.pseudoquark.block.SimpleBlocks.CrystalLamp(rgb, p);
	}

	public static void strippable(Block from, Block to) {
		StrippableBlockRegistry.register(from, to);
	}

	public static void addValid(BlockEntityType<?> type, Block b) {
		if (!(type.validBlocks instanceof java.util.HashSet)) type.validBlocks = new java.util.HashSet<>(type.validBlocks);
		type.validBlocks.add(b);
	}

	public static WoodType wood(ResourceLocation id) {
		return WoodTypeBuilder.copyOf(WoodType.OAK).register(id, BlockSetTypeBuilder.copyOf(BlockSetType.OAK).register(id));
	}

	/** Slime, honey and whatever the loader counts as such. */
	public static boolean sticky(BlockState b) {
		return b.is(Blocks.SLIME_BLOCK) || b.is(Blocks.HONEY_BLOCK);
	}
}
