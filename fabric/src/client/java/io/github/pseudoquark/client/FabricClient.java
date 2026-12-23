package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.*;

public final class FabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		PseudoQuarkClient.keys().forEach(KeyBindingHelper::registerKeyBinding);
		Renderers.entities(new Renderers.EntityRegistrar() {
			@Override
			public <T extends Entity> void add(EntityType<T> type, EntityRendererProvider<T> renderer) {
				EntityRenderers.register(type, renderer);
			}
		});
		Renderers.layers(net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap::putBlock);
		Renderers.colours(ColorProviderRegistry.BLOCK::register);
		ModelLoadingPlugin.register(c -> ClientPlatform.MODELS.forEach((id, key) -> c.addModel(key, SimpleUnbakedExtraModel.blockStateModel(id))));
		ItemLooks.init();
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PseudoQuark.id("usage_ticker"), (g, t) -> PqHud.ticker(g));
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PseudoQuark.id("hotbar_rows"), (g, t) -> PqHud.hotbarRows(g));
		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, PseudoQuark.id("elytra"), (g, t) -> PqHud.elytra(g));
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, PseudoQuark.id("crosshair"), (g, t) -> PqHud.aroundCrosshair(g));
		ItemTooltipCallback.EVENT.register(Tooltips::lines);
		TooltipComponentCallback.EVENT.register(d -> d instanceof Tooltips.Picture p ? Tooltips.view(p) : null);
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			ScreenHooks.opened(screen, Screens.getButtons(screen)::add);
			ScreenEvents.beforeRender(screen).register((s, g, x, y, t) -> ScreenHooks.beforeDraw(s));
			ScreenEvents.afterRender(screen).register((s, g, x, y, t) -> ScreenHooks.afterDraw(s, g));
			ScreenEvents.remove(screen).register(ScreenHooks::closed);
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> !ScreenHooks.key(s, e));
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !ScreenHooks.mouse(s, e));
		});
		ClientCommandRegistrationCallback.EVENT.register((d, access) -> PseudoQuarkClient.commands(d));
		ClientTickEvents.END_CLIENT_TICK.register(PseudoQuarkClient::tick);
		ClientPlayNetworking.registerGlobalReceiver(Net.State.TYPE, (state, c) -> PseudoQuarkClient.onState(state));
		ClientPlayNetworking.registerGlobalReceiver(Net.Emote.TYPE, (e, c) -> PseudoQuarkClient.onEmote(e));
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(PseudoQuarkClient::disconnected));
	}
}
