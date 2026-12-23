package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.*;

public final class FabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		PseudoQuarkClient.keys().forEach(KeyMappingHelper::registerKeyMapping);
		Renderers.entities(new Renderers.EntityRegistrar() {
			@Override
			public <T extends Entity> void add(EntityType<T> type, EntityRendererProvider<T> renderer) {
				EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, renderer);
			}
		});
		Renderers.colours((tints, block) -> BlockColorRegistry.register(tints, block));
		ModelLoadingPlugin.register(c -> ClientPlatform.MODELS.forEach((id, key) -> c.addModel(key, SimpleUnbakedExtraModel.blockStateModel(id))));
		ItemLooks.init();
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PseudoQuark.id("usage_ticker"), PqHud::ticker);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PseudoQuark.id("hotbar_rows"), PqHud::hotbarRows);
		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, PseudoQuark.id("elytra"), PqHud::elytra);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, PseudoQuark.id("crosshair"), PqHud::aroundCrosshair);
		ItemTooltipCallback.EVENT.register(Tooltips::lines);
		ClientTooltipComponentCallback.EVENT.register(d -> d instanceof Tooltips.Picture p ? Tooltips.view(p) : null);
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			ScreenHooks.opened(screen, Screens.getWidgets(screen)::add);
			ScreenEvents.beforeExtract(screen).register((s, g) -> ScreenHooks.beforeDraw(s));
			ScreenEvents.afterExtract(screen).register((s, g) -> ScreenHooks.afterDraw(s, g));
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
