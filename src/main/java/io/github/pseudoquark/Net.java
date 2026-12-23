package io.github.pseudoquark;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.TranslatableComponent;
import io.github.pseudoquark.hooks.*;
import java.util.*;
import java.util.function.*;
import io.github.pseudoquark.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The two directions of traffic: small requests from the client, feature states and emotes from the server. */
public final class Net {
	public static final int SORT_PLAYER = 0, SORT_CONTAINER = 1, INSERT = 2, EXTRACT = 3, HOTBAR = 4, SHARE = 5, LOCK_ROTATION = 6, EMOTE = 7;
	public static final List<String> EMOTES = Java8.list("wave", "nod", "shake", "salute", "cheer", "clap", "point", "shrug", "facepalm", "headbang", "weep", "dance");
	private static final Map<UUID, long[]> LAST = new HashMap<>();

	/** Something that knows its channel and how to write itself; the constructor taking a buffer reads it back. */
	public interface Message {
		ResourceLocation channel();

		void write(FriendlyByteBuf b);
	}

	/** A request without any trusted data: the server looks everything up itself. */
	public record Act(int op, int a, int b) implements Message {
		public static final ResourceLocation ID = PseudoQuark.id("act");

		public Act(FriendlyByteBuf b) {
			this(b.readVarInt(), b.readVarInt(), b.readVarInt());
		}

		@Override
		public ResourceLocation channel() {
			return ID;
		}

		@Override
		public void write(FriendlyByteBuf to) {
			to.writeVarInt(op).writeVarInt(a).writeVarInt(b);
		}
	}

	public record State(Map<String, Boolean> on, Map<String, Integer> options) implements Message {
		public static final ResourceLocation ID = PseudoQuark.id("features");

		public State(FriendlyByteBuf b) {
			this(read(b, FriendlyByteBuf::readBoolean), read(b, FriendlyByteBuf::readVarInt));
		}

		private static <V> Map<String, V> read(FriendlyByteBuf b, Function<FriendlyByteBuf, V> value) {
			Map<String, V> out = new HashMap<>();
			for (int n = b.readVarInt(); n > 0; n--) out.put(b.readUtf(32767), value.apply(b));
			return out;
		}

		private static <V> void write(FriendlyByteBuf b, Map<String, V> all, BiConsumer<FriendlyByteBuf, V> value) {
			b.writeVarInt(all.size());
			all.forEach((k, v) -> {
				b.writeUtf(k);
				value.accept(b, v);
			});
		}

		static State now() {
			Map<String, Boolean> on = new HashMap<>();
			Map<String, Integer> options = new HashMap<>();
			for (Features.Feature f : Features.all()) {
				if (f.side.equals("C")) continue;
				on.put(f.id, f.enabled);
				f.options.forEach((k, v) -> options.put(f.id + "." + k, v));
			}
			return new State(on, options);
		}

		@Override
		public ResourceLocation channel() {
			return ID;
		}

		@Override
		public void write(FriendlyByteBuf b) {
			write(b, on, FriendlyByteBuf::writeBoolean);
			write(b, options, FriendlyByteBuf::writeVarInt);
		}
	}

	public record Emote(int entity, int emote) implements Message {
		public static final ResourceLocation ID = PseudoQuark.id("emote");

		public Emote(FriendlyByteBuf b) {
			this(b.readVarInt(), b.readVarInt());
		}

		@Override
		public ResourceLocation channel() {
			return ID;
		}

		@Override
		public void write(FriendlyByteBuf b) {
			b.writeVarInt(entity).writeVarInt(emote);
		}
	}

	/** Colour of a dyed item frame; -1 for none. */
	public record FrameColor(int entity, int rgb) implements Message {
		public static final ResourceLocation ID = PseudoQuark.id("frame_color");

		public FrameColor(FriendlyByteBuf b) {
			this(b.readVarInt(), b.readInt());
		}

		public static FrameColor of(Entity e) {
			return new FrameColor(e.getId(), PqAttachments.FRAME_COLOR.get(e, -1));
		}

		@Override
		public ResourceLocation channel() {
			return ID;
		}

		@Override
		public void write(FriendlyByteBuf b) {
			b.writeVarInt(entity).writeInt(rgb);
		}
	}

	private Net() {}

	/** At most one use every `ticks` per player and kind of request. */
	private static boolean allowed(ServerPlayer p, int kind, int ticks) {
		long now = p.level.getServer().getTickCount();
		long[] last = LAST.computeIfAbsent(p.getUUID(), u -> new long[]{-10000, -10000});
		if (now - last[kind] < ticks) return false;
		last[kind] = now;
		return true;
	}

	public static void handle(ServerPlayer p, Act act) {
		switch (act.op) {
			case SORT_PLAYER, SORT_CONTAINER -> Inventories.sortRequest(p, act.op == SORT_CONTAINER);
			case INSERT, EXTRACT -> Inventories.transferRequest(p, act.op == INSERT, act.a != 0);
			case HOTBAR -> {
				if (Features.on("hotbar_changer") && !p.isSpectator() && p.isAlive() && p.containerMenu == p.inventoryMenu) Inventories.swapRow(p, act.a);
			}
			case SHARE -> share(p, act.a);
			case LOCK_ROTATION -> Placement.set(p, act.a, act.b);
			case EMOTE -> {
				if (act.a < 0 || act.a >= EMOTES.size() || !Features.on("emotes") || p.isSpectator() || !allowed(p, 1, 10)) return;
				Emote e = new Emote(p.getId(), act.a);
				Platform.tracking(p).forEach(o -> Platform.send(o, e));
				Platform.send(p, e);
			}
			default -> {}
		}
	}

	/** Only the slot number comes from the client, so nobody can show off an item they do not have. */
	private static void share(ServerPlayer p, int index) {
		if (!Features.on("item_sharing") || index < 0 || index >= p.containerMenu.slots.size()) return;
		Slot slot = p.containerMenu.slots.get(index);
		ItemStack s = slot.getItem();
		if (s.isEmpty() || !p.containerMenu.stillValid(p) || !allowed(p, 0, Features.opt("item_sharing", "cooldown"))) return;
		Component name = s.getCount() == 1 ? s.getDisplayName() : new TextComponent("").append(s.getDisplayName()).append(" x" + s.getCount());
		p.level.getServer().getPlayerList().broadcastMessage(new TranslatableComponent("pseudoquark.shared", p.getDisplayName(), name), ChatType.SYSTEM, Util.NIL_UUID);
	}

	/** Tells everybody about changed settings. */
	public static void broadcast(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) Platform.send(p, State.now());
	}

	public static void joined(ServerPlayer p) {
		Platform.send(p, State.now());
	}

	public static void left(ServerPlayer p) {
		LAST.remove(p.getUUID());
		Placement.clear(p);
	}
}
