package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.core.registries.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = PseudoQuark.ID, dist = Dist.CLIENT)
public final class NeoForgeClient {
	public NeoForgeClient(IEventBus mod) {
		mod.addListener(RegisterEvent.class, e -> {
			if (e.getRegistryKey() != ClientRegistries.ENTITY_RENDERER) return;
			Renderers.entities(new Renderers.EntityRegistrar() {
				@Override
				public <T extends Entity> void add(EntityType<T> type, EntityRendererProvider<T> renderer) {
					Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
				}
			});
			ItemLooks.init();
		});
		mod.addListener(RegisterKeyMappingsEvent.class, e -> PseudoQuarkClient.keys().forEach(e::register));
		mod.addListener(RegisterColorHandlersEvent.BlockTintSources.class, e -> Renderers.colours((tints, block) -> e.register(tints, block)));
		mod.addListener(ModelEvent.RegisterStandalone.class, e -> ClientPlatform.MODELS.forEach((id, key) -> e.register(key, SimpleUnbakedStandaloneModel.blockStateModel(id))));
		mod.addListener(RegisterClientTooltipComponentFactoriesEvent.class, e -> e.register(Tooltips.Picture.class, Tooltips::view));
		mod.addListener(RegisterHudLayersEvent.class, e -> {
			e.registerAbove(VanillaHudLayers.HOTBAR, PseudoQuark.id("usage_ticker"), PqHud::ticker);
			e.registerAbove(VanillaHudLayers.HOTBAR, PseudoQuark.id("hotbar_rows"), PqHud::hotbarRows);
			e.registerAbove(VanillaHudLayers.ARMOR_LEVEL, PseudoQuark.id("elytra"), PqHud::elytra);
			e.registerAbove(VanillaHudLayers.CROSSHAIR, PseudoQuark.id("crosshair"), PqHud::aroundCrosshair);
		});
		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener(ItemTooltipEvent.class, e -> Tooltips.lines(e.getItemStack(), e.getContext(), e.getFlags(), e.getToolTip()));
		game.addListener(ScreenEvent.Init.Post.class, e -> ScreenHooks.opened(e.getScreen(), e::addListener));
		game.addListener(ScreenEvent.Render.Pre.class, e -> ScreenHooks.beforeDraw(e.getScreen()));
		game.addListener(ScreenEvent.Render.Post.class, e -> ScreenHooks.afterDraw(e.getScreen(), e.getGuiGraphics()));
		game.addListener(ScreenEvent.Closing.class, e -> ScreenHooks.closed(e.getScreen()));
		game.addListener(ScreenEvent.KeyPressed.Pre.class, e -> {
			if (ScreenHooks.key(e.getScreen(), e.getKeyEvent())) e.setCanceled(true);
		});
		game.addListener(ScreenEvent.MouseButtonPressed.Pre.class, e -> {
			if (ScreenHooks.mouse(e.getScreen(), e.getMouseButtonEvent())) e.setCanceled(true);
		});
		game.addListener(RegisterClientCommandsEvent.class, e -> PseudoQuarkClient.commands(e.getDispatcher()));
		game.addListener(ClientTickEvent.Post.class, e -> PseudoQuarkClient.tick(Minecraft.getInstance()));
		game.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> Minecraft.getInstance().execute(PseudoQuarkClient::disconnected));
	}
}
