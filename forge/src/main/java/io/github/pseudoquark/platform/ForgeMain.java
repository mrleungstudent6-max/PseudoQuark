package io.github.pseudoquark.platform;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.world.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.*;
import net.minecraftforge.registries.*;

@Mod(PseudoQuark.ID)
public final class ForgeMain {
	/** Data condition: {"type": "pseudoquark:feature", "all": [{"feature": "<id>", "option": "<optional switch>"}]}. */
	private record FeatureCondition(List<Common.Switch> all) implements ICondition {
		static final MapCodec<FeatureCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Common.Switch.CODEC.codec().listOf().fieldOf("all").forGetter(FeatureCondition::all)).apply(i, FeatureCondition::new));

		@Override
		public boolean test(IContext context, DynamicOps<?> ops) {
			return all.stream().allMatch(Common.Switch::on);
		}

		@Override
		public MapCodec<? extends ICondition> codec() {
			return CODEC;
		}
	}

	private record Features(HolderGetter<PlacedFeature> placed) implements BiomeModifier {
		static final MapCodec<Features> CODEC = Common.PLACED.xmap(Features::new, Features::placed);

		@Override
		public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder b) {
			if (phase == Phase.ADD) Common.features(placed, biome, (step, f) -> b.generationSettings().addFeature(step, f));
		}

		@Override
		public MapCodec<? extends BiomeModifier> codec() {
			return CODEC;
		}
	}

	private static final List<ResourceKey<? extends Registry<?>>> USED = List.of(Registries.BLOCK, Registries.ITEM, Registries.ENTITY_TYPE, Registries.BLOCK_ENTITY_TYPE, Registries.CREATIVE_MODE_TAB, Registries.DATA_COMPONENT_TYPE,
		Registries.RECIPE_SERIALIZER, Registries.FEATURE_TYPE, Registries.BLOCK_STATE_PROVIDER_TYPE, Registries.SOUND_EVENT);
	public static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder.named(PseudoQuark.id("main")).networkProtocolVersion(1).optional().payloadChannel().play()
		.serverbound().addMain(Net.Act.TYPE, Net.Act.CODEC, (act, c) -> Net.handle(c.getSender(), act))
		.clientbound().addMain(Net.State.TYPE, Net.State.CODEC, (s, c) -> PseudoQuarkClient.onState(s))
		.addMain(Net.Emote.TYPE, Net.Emote.CODEC, (m, c) -> PseudoQuarkClient.onEmote(m))
		.addMain(EntityData.TYPE, EntityData.CODEC, (d, c) -> ForgeClient.apply(d))
		.build();
	/** Set right before the loot tables load. */
	public static volatile net.minecraft.resources.RegistryOps.RegistryInfoLookup lootRegistries;

	/** Forge opens its registries one at a time; ours are filled in one go, so all of them are opened for that moment. */
	private static void registerAll() {
		List<ForgeRegistry<?>> ours = new ArrayList<>();
		for (var key : USED) {
			ForgeRegistry<?> r = RegistryManager.ACTIVE.getRegistry(key.identifier());
			if (r != null) ours.add(r);
		}
		ours.forEach(ForgeRegistry::unfreeze);
		PseudoQuark.init();
		// Forge's own event for this does not reach the components of new stacks
		Common.defaults(new Common.Defaults() {
			@Override
			public <T> void set(Item item, DataComponentType<T> type, T value) {
				BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(item.builtInRegistryHolder().key(), (components, context, key) -> components.set(type, value));
			}
		});
		// Forge opens each of them again when its own turn comes
		ours.forEach(ForgeRegistry::freeze);
	}

	public ForgeMain(FMLJavaModLoadingContext context) {
		RegisterEvent.getBus(context.getModBusGroup()).addListener(e -> {
			if (e.getRegistryKey() == Registries.BLOCK) registerAll();
			e.register(ForgeRegistries.Keys.CONDITION_SERIALIZERS, PseudoQuark.id("feature"), () -> FeatureCondition.CODEC);
			e.register(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, PseudoQuark.id("features"), () -> Features.CODEC);
		});
		PlayerInteractEvent.RightClickBlock.BUS.addListener(e -> {
			InteractionResult r = Hooks.useBlock(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
			e.setCancellationResult(r);
			return r != InteractionResult.PASS;
		});
		PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(e -> {
			InteractionResult r = Hooks.useEntity(e.getEntity(), e.getLevel(), e.getHand(), e.getTarget());
			e.setCancellationResult(r);
			return r != InteractionResult.PASS;
		});
		PlayerInteractEvent.RightClickItem.BUS.addListener(e -> {
			InteractionResult r = Hooks.useItem(e.getEntity(), e.getLevel(), e.getHand());
			e.setCancellationResult(r);
			return r != InteractionResult.PASS;
		});
		ItemStackedOnOtherEvent.BUS.addListener(e -> {
			return Hooks.itemClick(e.getStackedOnItem(), e.getSlot(), e.getCarriedItem(), e.getCarriedSlotAccess(), e.getClickAction(), e.getPlayer());
		});
		// last, so that nobody can still call it off; a mere monitor is not told when nobody else listens
		LivingDeathEvent.BUS.addListener(Priority.LOWEST, e -> {
			if (!e.getEntity().level().isClientSide()) Hooks.fire(Hooks.DEATH, e.getEntity(), e.getSource());
		});
		EntityJoinLevelEvent.BUS.addListener(Priority.LOWEST, e -> {
			if (e.getLevel() instanceof ServerLevel l) Hooks.fire(Hooks.ENTITY_LOAD, e.getEntity(), l);
		});
		PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener(e -> {
			if (e.getEntity() instanceof ServerPlayer p) Hooks.fire(Hooks.CHANGED_LEVEL, p, p.level());
		});
		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(e -> {
			if (!(e.getEntity() instanceof ServerPlayer p)) return;
			Net.joined(p);
			Hooks.fire(Hooks.JOIN, p);
		});
		PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(e -> {
			if (!(e.getEntity() instanceof ServerPlayer p)) return;
			Hooks.fire(Hooks.LEAVE, p);
			Net.left(p);
		});
		PlayerEvent.StartTracking.BUS.addListener(e -> {
			if (e.getEntity() instanceof ServerPlayer p) Platform.startTracking(e.getTarget(), p);
		});
		ServerAboutToStartEvent.BUS.addListener(e -> Hooks.fire(Hooks.SERVER_STARTING, e.getServer()));
		ServerStoppedEvent.BUS.addListener(e -> Hooks.fire(Hooks.SERVER_STOPPED, e.getServer()));
		TickEvent.ServerTickEvent.Post.BUS.addListener(e -> Hooks.fire(Hooks.SERVER_TICK, e.server()));
		TickEvent.LevelTickEvent.Post.BUS.addListener(e -> {
			if (e.level() instanceof ServerLevel l) Hooks.fire(Hooks.LEVEL_TICK, l);
		});
		LootTableLoadEvent.BUS.addListener(e -> {
			if (lootRegistries != null) Common.loot(e.getName(), net.minecraft.resources.RegistryOps.create(JsonOps.INSTANCE, lootRegistries), e.getTable());
		});
		if (FMLEnvironment.dist.isClient()) ForgeClient.init(context.getModBusGroup());
	}
}
