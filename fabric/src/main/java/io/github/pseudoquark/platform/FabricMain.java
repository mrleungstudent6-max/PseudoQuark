package io.github.pseudoquark.platform;

import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import io.github.pseudoquark.world.WorldHooks;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.resource.conditions.v1.*;
import net.minecraft.util.GsonHelper;

public final class FabricMain implements ModInitializer {
	@Override
	public void onInitialize() {
		// Data condition: {"condition": "pseudoquark:feature", "feature": "<id>", "option": "<optional switch>"}
		ResourceConditions.register(PseudoQuark.id("feature"), j -> PseudoQuark.enabled(GsonHelper.getAsString(j, "feature"), Optional.ofNullable(GsonHelper.getAsString(j, "option", null))));
		PseudoQuark.init();
		for (BiomeRule r : WorldHooks.RULES)
			BiomeModifications.create(r.placed().location()).add(ModificationPhase.ADDITIONS, c -> r.where().test(c.getBiomeRegistryEntry()), c -> c.getGenerationSettings().addFeature(r.step(), r.placed()));
		UseBlockCallback.EVENT.register(Hooks::useBlock);
		UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> Hooks.useEntity(p, l, hand, e));
		UseItemCallback.EVENT.register((p, l, hand) -> new net.minecraft.world.InteractionResultHolder<>(Hooks.useItem(p, l, hand), p.getItemInHand(hand)));
		PlayerBlockBreakEvents.AFTER.register((l, p, pos, state, be) -> Hooks.afterBreak(l, p, pos, state));
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> Hooks.fire(Hooks.DEATH, e, source));
		ServerPlayerEvents.COPY_FROM.register(Platform::copy);
		ServerEntityEvents.ENTITY_LOAD.register((e, l) -> Hooks.fire(Hooks.ENTITY_LOAD, e, l));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> Hooks.fire(Hooks.CHANGED_LEVEL, p, to));
		ServerLifecycleEvents.SERVER_STARTING.register(s -> Hooks.fire(Hooks.SERVER_STARTING, s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> Hooks.fire(Hooks.SERVER_STOPPED, s));
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, resources, ok) -> TweakHooks.refresh());
		ServerTickEvents.END_SERVER_TICK.register(s -> Hooks.fire(Hooks.SERVER_TICK, s));
		ServerTickEvents.END_WORLD_TICK.register(l -> Hooks.fire(Hooks.LEVEL_TICK, l));
		LootTableEvents.MODIFY.register((resources, loot, id, builder, source) -> {
			if (!source.isBuiltin()) return;
			Hooks.extraLoot(id, p -> builder.pool(p));
			var extra = WorldHooks.extraChoice(id);
			if (extra != null) builder.modifyPools(p -> p.with(extra));
		});
		ServerPlayNetworking.registerGlobalReceiver(Net.Act.ID, (server, p, handler, buf, sender) -> {
			Net.Act act = new Net.Act(buf);
			server.execute(() -> Net.handle(p, act));
		});
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> Net.joined(h.player));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> Net.left(h.player));
	}
}
