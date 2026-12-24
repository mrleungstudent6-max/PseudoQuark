package io.github.pseudoquark.platform;

import io.github.pseudoquark.PseudoQuark;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** What Forge and NeoForge share; the few differences are in Loader. */
public final class Platform {
	/** Both loaders carry this part of a player's data over to the new body after death. */
	private static final String KEPT = "PlayerPersisted";

	private Platform() {}

	public static Path configDir() {
		return Loader.configDir();
	}

	private static CompoundTag data(Entity e, Attach<?> a, boolean create) {
		CompoundTag at = e.getPersistentData();
		for (String key : a.keepOnDeath() && e instanceof Player ? List.of(KEPT, PseudoQuark.ID) : List.of(PseudoQuark.ID)) {
			Optional<CompoundTag> next = at.getCompound(key);
			if (next.isEmpty()) {
				if (!create) return null;
				at.put(key, new CompoundTag());
			}
			at = at.getCompound(key).orElseThrow();
		}
		return at;
	}

	static <T> T getData(Entity e, Attach<T> a) {
		CompoundTag at = data(e, a, false);
		Tag t = at == null ? null : at.get(a.id());
		return t == null ? null : a.codec().parse(NbtOps.INSTANCE, t).result().orElse(null);
	}

	static <T> void setData(Entity e, Attach<T> a, T v) {
		CompoundTag at = data(e, a, v != null);
		if (v != null) at.put(a.id(), a.codec().encodeStart(NbtOps.INSTANCE, v).getOrThrow());
		else if (at != null) at.remove(a.id());
		if (a.sync() != null && e.level() instanceof ServerLevel) {
			EntityData<T> update = new EntityData<>(e.getId(), a, v);
			tracking(e).forEach(p -> send(p, update));
			if (e instanceof ServerPlayer p) send(p, update);
		}
	}

	/** Tells a player who starts to see an entity about its synced state. */
	public static void startTracking(Entity e, ServerPlayer p) {
		for (Attach<?> a : io.github.pseudoquark.PqAttachments.ALL) if (a.sync() != null) startTracking(e, p, a);
	}

	private static <T> void startTracking(Entity e, ServerPlayer p, Attach<T> a) {
		T v = getData(e, a);
		if (v != null) send(p, new EntityData<>(e.getId(), a, v));
	}

	/** Does nothing for clients without the mod. */
	public static void send(ServerPlayer p, CustomPacketPayload payload) {
		Loader.send(p, payload);
	}

	/** Players who can see the entity, without the entity itself. */
	public static Collection<ServerPlayer> tracking(Entity e) {
		if (!(e.level() instanceof ServerLevel l)) return List.of();
		ChunkMap.TrackedEntity t = l.getChunkSource().chunkMap.entityMap.get(e.getId());
		return t == null ? List.of() : t.seenBy.stream().map(c -> c.getPlayer()).filter(p -> p != e).collect(Collectors.toList());
	}

	public static CreativeModeTab.Builder tab() {
		return CreativeModeTab.builder();
	}

	public static void flammable(Block b, int ignite, int burn) {
		((FireBlock) Blocks.FIRE).setFlammable(b, ignite, burn);
	}

	/** A lamp whose own colour also reaches the beacon's beam. */
	public static io.github.pseudoquark.block.SimpleBlocks.CrystalLamp lamp(int rgb, net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
		return Loader.lamp(rgb, p);
	}

	public static void strippable(Block from, Block to) {
		Stripping.add(from, to);
	}

	public static void addValid(BlockEntityType<?> type, Block b) {
		Set<Block> all = new HashSet<>(type.validBlocks);
		all.add(b);
		type.validBlocks = all;
	}

	public static WoodType wood(Identifier id) {
		return WoodType.register(new WoodType(id.toString(), new BlockSetType(id.toString())));
	}

	/** Slime, honey and whatever the loader counts as such. */
	public static boolean sticky(BlockState b) {
		return b.isStickyBlock();
	}
}
