package io.github.pseudoquark.platform;

import com.mojang.serialization.*;
import io.github.pseudoquark.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.world.*;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.*;

@Mod(PseudoQuark.ID)
public final class NeoForgeMain {
	/** Data condition: {"type": "pseudoquark:feature", "feature": "<id>", "option": "<optional switch>"}. */
	private record FeatureCondition(Common.Switch what) implements ICondition {
		static final MapCodec<FeatureCondition> CODEC = Common.Switch.CODEC.xmap(FeatureCondition::new, FeatureCondition::what);

		@Override
		public boolean test(IContext context) {
			return what.on();
		}

		@Override
		public MapCodec<? extends ICondition> codec() {
			return CODEC;
		}
	}

	private record Features(HolderGetter<PlacedFeature> placed) implements BiomeModifier {
		static final MapCodec<Features> CODEC = Common.PLACED.xmap(Features::new, Features::placed);

		@Override
		public void modify(RegistryAccess registries, Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder b) {
			if (phase == Phase.ADD) Common.features(placed, biome, (step, f) -> b.getGenerationSettings().addFeature(step, f));
		}

		@Override
		public MapCodec<? extends BiomeModifier> codec() {
			return CODEC;
		}
	}

	public NeoForgeMain(IEventBus mod) {
		mod.addListener(RegisterEvent.class, e -> {
			// all registries are open during the whole round of these events
			if (e.getRegistryKey() == Registries.BLOCK) PseudoQuark.init();
			e.register(NeoForgeRegistries.Keys.CONDITION_CODECS, PseudoQuark.id("feature"), () -> FeatureCondition.CODEC);
			e.register(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, PseudoQuark.id("features"), () -> Features.CODEC);
		});
		mod.addListener(ModifyDefaultComponentsEvent.class, e -> Common.defaults(new Common.Defaults() {
			@Override
			public <T> void set(Item item, DataComponentType<T> type, T value) {
				e.modify(item, (b, c, i) -> b.set(type, value));
			}
		}));
		mod.addListener(RegisterPayloadHandlersEvent.class, e -> {
			PayloadRegistrar r = e.registrar("1").optional();
			r.playToServer(Net.Act.TYPE, Net.Act.CODEC, (act, c) -> Net.handle((ServerPlayer) c.player(), act));
			r.playToClient(Net.State.TYPE, Net.State.CODEC, (s, c) -> io.github.pseudoquark.client.PseudoQuarkClient.onState(s));
			r.playToClient(Net.Emote.TYPE, Net.Emote.CODEC, (m, c) -> io.github.pseudoquark.client.PseudoQuarkClient.onEmote(m));
			r.playToClient(EntityData.TYPE, EntityData.CODEC, (d, c) -> d.apply(c.player().level()));
		});
		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener(PlayerInteractEvent.RightClickBlock.class, e -> {
			InteractionResult r = Hooks.useBlock(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
			if (r == InteractionResult.PASS) return;
			e.setCancellationResult(r);
			e.setCanceled(true);
		});
		game.addListener(PlayerInteractEvent.EntityInteract.class, e -> {
			InteractionResult r = Hooks.useEntity(e.getEntity(), e.getLevel(), e.getHand(), e.getTarget());
			if (r == InteractionResult.PASS) return;
			e.setCancellationResult(r);
			e.setCanceled(true);
		});
		game.addListener(PlayerInteractEvent.RightClickItem.class, e -> {
			InteractionResult r = Hooks.useItem(e.getEntity(), e.getLevel(), e.getHand());
			if (r == InteractionResult.PASS) return;
			e.setCancellationResult(r);
			e.setCanceled(true);
		});
		game.addListener(ItemStackedOnOtherEvent.class, e -> {
			if (Hooks.itemClick(e.getStackedOnItem(), e.getSlot(), e.getCarriedItem(), e.getCarriedSlotAccess(), e.getClickAction(), e.getPlayer())) e.setCanceled(true);
		});
		// last, so that nobody can still call the death off
		game.addListener(EventPriority.LOWEST, LivingDeathEvent.class, e -> {
			if (!e.getEntity().level().isClientSide()) Hooks.fire(Hooks.DEATH, e.getEntity(), e.getSource());
		});
		game.addListener(EventPriority.LOWEST, EntityJoinLevelEvent.class, e -> {
			if (e.getLevel() instanceof ServerLevel l) Hooks.fire(Hooks.ENTITY_LOAD, e.getEntity(), l);
		});
		game.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, e -> {
			if (e.getEntity() instanceof ServerPlayer p) Hooks.fire(Hooks.CHANGED_LEVEL, p, p.level());
		});
		game.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
			if (!(e.getEntity() instanceof ServerPlayer p)) return;
			Net.joined(p);
			Hooks.fire(Hooks.JOIN, p);
		});
		game.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> {
			if (!(e.getEntity() instanceof ServerPlayer p)) return;
			Hooks.fire(Hooks.LEAVE, p);
			Net.left(p);
		});
		game.addListener(PlayerEvent.StartTracking.class, e -> {
			if (e.getEntity() instanceof ServerPlayer p) Platform.startTracking(e.getTarget(), p);
		});
		game.addListener(ServerAboutToStartEvent.class, e -> Hooks.fire(Hooks.SERVER_STARTING, e.getServer()));
		game.addListener(ServerStoppedEvent.class, e -> Hooks.fire(Hooks.SERVER_STOPPED, e.getServer()));
		game.addListener(ServerTickEvent.Post.class, e -> Hooks.fire(Hooks.SERVER_TICK, e.getServer()));
		game.addListener(LevelTickEvent.Post.class, e -> {
			if (e.getLevel() instanceof ServerLevel l) Hooks.fire(Hooks.LEVEL_TICK, l);
		});
		game.addListener(LootTableLoadEvent.class, e -> Common.loot(e.getName(), RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
			@Override
			@SuppressWarnings("unchecked")
			public <T> java.util.Optional<HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
				return (java.util.Optional<HolderGetter<T>>) e.getRegistries().<T>lookup(key);
			}
		}), e.getTable()));
	}
}
