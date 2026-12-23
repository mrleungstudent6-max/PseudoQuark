package io.github.pseudoquark.platform;

import java.util.*;
import java.util.function.*;
import net.minecraft.resources.RegistryOps;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.phys.BlockHitResult;

/** Game events in one shape for every loader. Features add handlers; each loader's Platform forwards its own events to the `fire` methods. */
public final class Hooks {
	public interface UseBlock {
		InteractionResult use(Player p, Level l, InteractionHand hand, BlockHitResult hit);
	}

	public interface UseEntity {
		InteractionResult use(Player p, Level l, InteractionHand hand, Entity e);
	}

	public interface UseItem {
		InteractionResult use(Player p, Level l, InteractionHand hand);
	}

	public interface AfterBreak {
		void broken(Level l, Player p, BlockPos pos, BlockState state);
	}

	public interface ItemClick {
		/** True when the click has been dealt with. */
		boolean click(ItemStack inSlot, Slot slot, ItemStack carried, SlotAccess cursor, ClickAction action, Player p);
	}

	public interface ExtraLoot {
		/** Adds whole pools to a vanilla loot table. */
		void add(ResourceLocation table, RegistryOps<com.google.gson.JsonElement> registries, Consumer<LootPool> out);
	}

	public static final List<UseBlock> USE_BLOCK = new ArrayList<>();
	public static final List<UseEntity> USE_ENTITY = new ArrayList<>();
	public static final List<UseItem> USE_ITEM = new ArrayList<>();
	public static final List<AfterBreak> AFTER_BREAK = new ArrayList<>();
	public static final List<ItemClick> ITEM_CLICK = new ArrayList<>();
	public static final List<ExtraLoot> EXTRA_LOOT = new ArrayList<>();
	public static final List<BiConsumer<LivingEntity, DamageSource>> DEATH = new ArrayList<>();
	public static final List<BiConsumer<Entity, ServerLevel>> ENTITY_LOAD = new ArrayList<>();
	public static final List<BiConsumer<ServerPlayer, ServerLevel>> CHANGED_LEVEL = new ArrayList<>();
	public static final List<Consumer<ServerPlayer>> JOIN = new ArrayList<>(), LEAVE = new ArrayList<>();
	public static final List<Consumer<MinecraftServer>> SERVER_STARTING = new ArrayList<>(), SERVER_STOPPED = new ArrayList<>(), SERVER_TICK = new ArrayList<>();
	public static final List<Consumer<ServerLevel>> LEVEL_TICK = new ArrayList<>();

	private Hooks() {}

	/** Success is announced by the client alone, or everybody would see the arm swing twice. */
	private static InteractionResult sided(InteractionResult r, Level l) {
		return r == InteractionResult.SUCCESS ? InteractionResult.sidedSuccess(l.isClientSide()) : r;
	}

	public static InteractionResult useBlock(Player p, Level l, InteractionHand hand, BlockHitResult hit) {
		for (UseBlock h : USE_BLOCK) {
			InteractionResult r = h.use(p, l, hand, hit);
			if (r != InteractionResult.PASS) return sided(r, l);
		}
		return InteractionResult.PASS;
	}

	public static InteractionResult useEntity(Player p, Level l, InteractionHand hand, Entity e) {
		for (UseEntity h : USE_ENTITY) {
			InteractionResult r = h.use(p, l, hand, e);
			if (r != InteractionResult.PASS) return sided(r, l);
		}
		return InteractionResult.PASS;
	}

	public static InteractionResult useItem(Player p, Level l, InteractionHand hand) {
		for (UseItem h : USE_ITEM) {
			InteractionResult r = h.use(p, l, hand);
			if (r != InteractionResult.PASS) return sided(r, l);
		}
		return InteractionResult.PASS;
	}

	public static void afterBreak(Level l, Player p, BlockPos pos, BlockState state) {
		AFTER_BREAK.forEach(h -> h.broken(l, p, pos, state));
	}

	public static boolean itemClick(ItemStack inSlot, Slot slot, ItemStack carried, SlotAccess cursor, ClickAction action, Player p) {
		for (ItemClick h : ITEM_CLICK) if (h.click(inSlot, slot, carried, cursor, action, p)) return true;
		return false;
	}

	public static void extraLoot(ResourceLocation table, RegistryOps<com.google.gson.JsonElement> registries, Consumer<LootPool> out) {
		if (table.getNamespace().equals("minecraft")) EXTRA_LOOT.forEach(h -> h.add(table, registries, out));
	}

	public static <T> void fire(List<Consumer<T>> handlers, T value) {
		handlers.forEach(h -> h.accept(value));
	}

	public static <A, B> void fire(List<BiConsumer<A, B>> handlers, A a, B b) {
		handlers.forEach(h -> h.accept(a, b));
	}
}
