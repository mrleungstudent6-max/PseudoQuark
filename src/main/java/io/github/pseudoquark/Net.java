package io.github.pseudoquark;

import io.github.pseudoquark.hooks.*;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The two directions of traffic: small requests from the client, feature states and emotes from the server. */
public final class Net {
	public static final int SORT_PLAYER = 0, SORT_CONTAINER = 1, INSERT = 2, EXTRACT = 3, HOTBAR = 4, SHARE = 5, LOCK_ROTATION = 6, EMOTE = 7;
	public static final List<String> EMOTES = List.of("wave", "nod", "shake", "salute", "cheer", "clap", "point", "shrug", "facepalm", "headbang", "weep", "dance");
	private static final Map<UUID, long[]> LAST = new HashMap<>();

	/** A request without any trusted data: the server looks everything up itself. */
	public record Act(int op, int a, int b) implements CustomPacketPayload {
		public static final Type<Act> TYPE = new Type<>(PseudoQuark.id("act"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::op, ByteBufCodecs.VAR_INT, Act::a, ByteBufCodecs.VAR_INT, Act::b, Act::new);

		@Override
		public Type<Act> type() {
			return TYPE;
		}
	}

	public record State(Map<String, Boolean> on, Map<String, Integer> options) implements CustomPacketPayload {
		public static final Type<State> TYPE = new Type<>(PseudoQuark.id("features"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.BOOL), State::on, ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), State::options, State::new);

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
		public Type<State> type() {
			return TYPE;
		}
	}

	public record Emote(int entity, int emote) implements CustomPacketPayload {
		public static final Type<Emote> TYPE = new Type<>(PseudoQuark.id("emote"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Emote> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Emote::entity, ByteBufCodecs.VAR_INT, Emote::emote, Emote::new);

		@Override
		public Type<Emote> type() {
			return TYPE;
		}
	}

	private Net() {}

	/** At most one use every `ticks` per player and kind of request. */
	private static boolean allowed(ServerPlayer p, int kind, int ticks) {
		long now = p.level().getServer().getTickCount();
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
				for (ServerPlayer o : PlayerLookup.tracking(p)) if (ServerPlayNetworking.canSend(o, Emote.TYPE)) ServerPlayNetworking.send(o, e);
				if (ServerPlayNetworking.canSend(p, Emote.TYPE)) ServerPlayNetworking.send(p, e);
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
		Component name = s.getCount() == 1 ? s.getDisplayName() : Component.empty().append(s.getDisplayName()).append(" x" + s.getCount());
		p.level().getServer().getPlayerList().broadcastSystemMessage(Component.translatable("pseudoquark.shared", p.getDisplayName(), name), false);
	}

	/** Tells everybody about changed settings. */
	public static void broadcast(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) if (ServerPlayNetworking.canSend(p, State.TYPE)) ServerPlayNetworking.send(p, State.now());
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(Act.TYPE, Act.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Emote.TYPE, Emote.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Act.TYPE, (act, c) -> handle(c.player(), act));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			if (ServerPlayNetworking.canSend(h.player, State.TYPE)) sender.sendPacket(State.now());
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
			LAST.remove(h.player.getUUID());
			Placement.clear(h.player);
		});
	}
}
