package io.github.pseudoquark.platform;

import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import io.github.pseudoquark.world.WorldHooks;
import java.util.Arrays;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.loot.v1.event.LootTableLoadingCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.world.level.storage.loot.LootPool;

public final class FabricMain implements ModInitializer {
	@Override
	public void onInitialize() {
		PseudoQuark.init();
		for (BiomeRule r : WorldHooks.RULES)
			BiomeModifications.create(r.placed().location()).add(ModificationPhase.ADDITIONS, c -> r.where().test(new BiomeRule.Place(c.getBiomeKey(), c.getBiome())), c -> c.getGenerationSettings().addFeature(r.step(), r.placed()));
		BiomeModifications.create(PseudoQuark.id("glimmering_weald")).add(ModificationPhase.ADDITIONS, c -> WorldHooks.wealdBelow(new BiomeRule.Place(c.getBiomeKey(), c.getBiome())), c -> c.getGenerationSettings().addBuiltInStructure(WorldHooks.WEALD));
		UseBlockCallback.EVENT.register(Hooks::useBlock);
		UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> Hooks.useEntity(p, l, hand, e));
		UseItemCallback.EVENT.register((p, l, hand) -> new net.minecraft.world.InteractionResultHolder<>(Hooks.useItem(p, l, hand), p.getItemInHand(hand)));
		PlayerBlockBreakEvents.AFTER.register((l, p, pos, state, be) -> Hooks.afterBreak(l, p, pos, state));
		ServerPlayerEvents.COPY_FROM.register(Platform::copy);
		ServerEntityEvents.ENTITY_LOAD.register((e, l) -> Hooks.fire(Hooks.ENTITY_LOAD, e, l));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> Hooks.fire(Hooks.CHANGED_LEVEL, p, to));
		ServerLifecycleEvents.SERVER_STARTING.register(s -> Hooks.fire(Hooks.SERVER_STARTING, s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> Hooks.fire(Hooks.SERVER_STOPPED, s));
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, resources, ok) -> TweakHooks.refresh());
		ServerTickEvents.END_SERVER_TICK.register(s -> Hooks.fire(Hooks.SERVER_TICK, s));
		ServerTickEvents.END_WORLD_TICK.register(l -> Hooks.fire(Hooks.LEVEL_TICK, l));
		LootTableLoadingCallback.EVENT.register((resources, loot, id, table, setter) -> {
			var extra = WorldHooks.extraChoice(id);
			if (extra != null) for (LootPool p : table.build().pools) {
				p.entries = Arrays.copyOf(p.entries, p.entries.length + 1);
				p.entries[p.entries.length - 1] = extra;
			}
			Hooks.extraLoot(id, table::withPool);
		});
		ServerPlayNetworking.registerGlobalReceiver(Net.Act.ID, (server, p, handler, buf, sender) -> {
			Net.Act act = new Net.Act(buf);
			server.execute(() -> Net.handle(p, act));
		});
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> Net.joined(h.player));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> Net.left(h.player));
	}
}
