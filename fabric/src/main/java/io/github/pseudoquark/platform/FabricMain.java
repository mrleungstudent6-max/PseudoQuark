package io.github.pseudoquark.platform;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import io.github.pseudoquark.world.WorldHooks;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.item.v1.*;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.resource.conditions.v1.*;
import net.fabricmc.fabric.api.util.*;
import net.minecraft.resources.RegistryOps;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;

public final class FabricMain implements ModInitializer {
	/** Data condition: {"condition": "pseudoquark:feature", "feature": "<id>", "option": "<optional switch>"}. */
	public record FeatureCondition(String feature, Optional<String> option) implements ResourceCondition {
		public static final MapCodec<FeatureCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.fieldOf("feature").forGetter(FeatureCondition::feature), Codec.STRING.optionalFieldOf("option").forGetter(FeatureCondition::option)).apply(i, FeatureCondition::new));
		public static final ResourceConditionType<FeatureCondition> TYPE = ResourceConditionType.create(PseudoQuark.id("feature"), CODEC);

		@Override
		public ResourceConditionType<?> getType() {
			return TYPE;
		}

		@Override
		public boolean test(RegistryOps.RegistryInfoLookup registries) {
			return PseudoQuark.enabled(feature, option);
		}
	}

	@Override
	public void onInitialize() {
		ResourceConditions.register(FeatureCondition.TYPE);
		Platform.registerData();
		PseudoQuark.init();
		for (BiomeRule r : WorldHooks.RULES)
			BiomeModifications.create(r.placed().identifier()).add(ModificationPhase.ADDITIONS, c -> r.where().test(c.getBiomeHolder()), c -> c.getGenerationSettings().addFeature(r.step(), r.placed()));
		UseBlockCallback.EVENT.register(Hooks::useBlock);
		UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> Hooks.useEntity(p, l, hand, e));
		UseItemCallback.EVENT.register(Hooks::useItem);
		PlayerBlockBreakEvents.AFTER.register((l, p, pos, state, be) -> Hooks.afterBreak(l, p, pos, state));
		ItemClickBehaviorCallback.EVENT.register((inSlot, slot, carried, cursor, action, p) -> Hooks.itemClick(inSlot, slot, carried, cursor, action, p) ? EventResult.DENY : EventResult.PASS);
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> Hooks.fire(Hooks.DEATH, e, source));
		ServerEntityEvents.ENTITY_LOAD.register((e, l) -> Hooks.fire(Hooks.ENTITY_LOAD, e, l));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((p, from, to) -> Hooks.fire(Hooks.CHANGED_LEVEL, p, to));
		ServerPlayerEvents.JOIN.register(p -> Hooks.fire(Hooks.JOIN, p));
		ServerPlayerEvents.LEAVE.register(p -> Hooks.fire(Hooks.LEAVE, p));
		ServerLifecycleEvents.SERVER_STARTING.register(s -> Hooks.fire(Hooks.SERVER_STARTING, s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> Hooks.fire(Hooks.SERVER_STOPPED, s));
		ServerTickEvents.END_SERVER_TICK.register(s -> Hooks.fire(Hooks.SERVER_TICK, s));
		ServerTickEvents.END_LEVEL_TICK.register(l -> Hooks.fire(Hooks.LEVEL_TICK, l));
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (!source.isBuiltin()) return;
			Hooks.extraLoot(key.identifier(), RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, registries), p -> builder.pool(p));
			var extra = WorldHooks.extraChoice(key.identifier());
			if (extra != null) builder.modifyPools(p -> p.add(extra));
		});
		EnchantmentEvents.ALLOW_ENCHANTING.register((e, stack, context) -> ToolHooks.alsoTakes(stack, e) ? TriState.TRUE : TriState.DEFAULT);
		DefaultItemComponentEvents.MODIFY.register(c -> TweakHooks.defaults(new TweakHooks.ComponentSetter() {
			@Override
			public <T> void set(Item item, DataComponentType<T> type, T value) {
				c.modify(item, (b, lookup, i) -> b.set(type, value));
			}
		}));
		PayloadTypeRegistry.serverboundPlay().register(Net.Act.TYPE, Net.Act.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Net.State.TYPE, Net.State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Net.Emote.TYPE, Net.Emote.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Net.Act.TYPE, (act, c) -> Net.handle(c.player(), act));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> Net.joined(h.player));
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> Net.left(h.player));
	}
}
