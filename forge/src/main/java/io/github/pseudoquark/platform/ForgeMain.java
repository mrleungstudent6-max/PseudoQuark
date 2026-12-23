package io.github.pseudoquark.platform;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.registries.*;
import net.minecraftforge.network.*;
import net.minecraftforge.event.server.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.*;
import net.minecraftforge.common.world.*;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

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
			if (phase == Phase.ADD) Common.features(placed, biome, (step, f) -> b.getGenerationSettings().addFeature(step, f));
		}

		@Override
		public MapCodec<? extends BiomeModifier> codec() {
			return CODEC;
		}
	}

	private static final List<ResourceKey<? extends Registry<?>>> USED = List.of(Registries.BLOCK, Registries.ITEM, Registries.ENTITY_TYPE, Registries.BLOCK_ENTITY_TYPE, Registries.CREATIVE_MODE_TAB, Registries.DATA_COMPONENT_TYPE,
		Registries.RECIPE_SERIALIZER, Registries.FEATURE, Registries.BLOCK_STATE_PROVIDER_TYPE, Registries.SOUND_EVENT);
	public static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder.named(PseudoQuark.id("main")).networkProtocolVersion(1).optional().payloadChannel().play()
		.serverbound().addMain(Net.Act.TYPE, Net.Act.CODEC, (act, c) -> Net.handle(c.getSender(), act))
		.clientbound().addMain(Net.State.TYPE, Net.State.CODEC, (s, c) -> PseudoQuarkClient.onState(s))
		.addMain(Net.Emote.TYPE, Net.Emote.CODEC, (m, c) -> PseudoQuarkClient.onEmote(m))
		.addMain(EntityData.TYPE, EntityData.CODEC, (d, c) -> ForgeClient.apply(d))
		.build();
	/** Set right before the loot tables load. */
	public static volatile net.minecraft.resources.RegistryOps<com.google.gson.JsonElement> lootRegistries;

	/** Forge opens its registries one at a time; ours are filled in one go, so all of them are opened for that moment. */
	private static void registerAll() {
		List<ForgeRegistry<?>> ours = new ArrayList<>();
		for (var key : USED) {
			ForgeRegistry<?> r = RegistryManager.ACTIVE.getRegistry(key.location());
			if (r != null) ours.add(r);
		}
		ours.forEach(ForgeRegistry::unfreeze);
		PseudoQuark.init();
		// Forge opens each of them again when its own turn comes
		ours.forEach(ForgeRegistry::freeze);
	}

	public ForgeMain(FMLJavaModLoadingContext context) {
		context.getModEventBus().addListener(EventPriority.NORMAL, false, RegisterEvent.class, e -> {
			if (e.getRegistryKey() == Registries.BLOCK) registerAll();
			e.register(ForgeRegistries.Keys.CONDITION_SERIALIZERS, PseudoQuark.id("feature"), () -> FeatureCondition.CODEC);
			e.register(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, PseudoQuark.id("features"), () -> Features.CODEC);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.RightClickBlock.class, e -> {
			InteractionResult r = Hooks.useBlock(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
			if (r == InteractionResult.PASS) return;
			e.setCancellationResult(r);
			e.setCanceled(true);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.EntityInteractSpecific.class, e -> {
			InteractionResult r = Hooks.useEntity(e.getEntity(), e.getLevel(), e.getHand(), e.getTarget());
			if (r == InteractionResult.PASS) return;
			e.setCancellationResult(r);
			e.setCanceled(true);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.RightClickItem.class, e -> {
			InteractionResult r = Hooks.useItem(e.getEntity(), e.getLevel(), e.getHand());
			if (r == InteractionResult.PASS) return;
			e.setCancellationResult(r);
			e.setCanceled(true);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.BlockToolModificationEvent.class, e -> {
			if (e.getToolAction() == ToolActions.AXE_STRIP && Stripping.of(e.getState()) != null) e.setFinalState(Stripping.of(e.getState()));
		});
		// the event mixes up its two stacks in this version, so ask the slots
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ItemStackedOnOtherEvent.class, e -> {
			if (Hooks.itemClick(e.getSlot().getItem(), e.getSlot(), e.getCarriedSlotAccess().get(), e.getCarriedSlotAccess(), e.getClickAction(), e.getPlayer())) e.setCanceled(true);
		});
		// last, so that nobody can still call it off; a mere monitor is not told when nobody else listens
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
			if (!e.getEntity().level().isClientSide()) Hooks.fire(Hooks.DEATH, e.getEntity(), e.getSource());
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, EntityJoinLevelEvent.class, e -> {
			if (e.getLevel() instanceof ServerLevel l) Hooks.fire(Hooks.ENTITY_LOAD, e.getEntity(), l);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerEvent.PlayerChangedDimensionEvent.class, e -> {
			if (e.getEntity() instanceof ServerPlayer p) Hooks.fire(Hooks.CHANGED_LEVEL, p, p.serverLevel());
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerEvent.PlayerLoggedInEvent.class, e -> {
			if (!(e.getEntity() instanceof ServerPlayer p)) return;
			Net.joined(p);
			Hooks.fire(Hooks.JOIN, p);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerEvent.PlayerLoggedOutEvent.class, e -> {
			if (!(e.getEntity() instanceof ServerPlayer p)) return;
			Hooks.fire(Hooks.LEAVE, p);
			Net.left(p);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerEvent.StartTracking.class, e -> {
			if (e.getEntity() instanceof ServerPlayer p) Platform.startTracking(e.getTarget(), p);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerAboutToStartEvent.class, e -> Hooks.fire(Hooks.SERVER_STARTING, e.getServer()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerStoppedEvent.class, e -> Hooks.fire(Hooks.SERVER_STOPPED, e.getServer()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.Post.class, e -> Hooks.fire(Hooks.SERVER_TICK, e.getServer()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.LevelTickEvent.Post.class, e -> {
			if (e.level instanceof ServerLevel l) Hooks.fire(Hooks.LEVEL_TICK, l);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LootTableLoadEvent.class, e -> {
			if (lootRegistries != null) Common.loot(e.getName(), lootRegistries, e.getTable());
		});
		if (FMLEnvironment.dist.isClient()) ForgeClient.init(context.getModEventBus());
	}
}
