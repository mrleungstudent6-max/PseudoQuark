package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.command.v1.ClientCommandManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.renderer.entity.*;
import java.util.function.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;

public final class FabricClient implements ClientModInitializer {
	/** Read on the network thread, handled on the main one. */
	private static <T> void receive(ResourceLocation channel, Function<FriendlyByteBuf, T> read, Consumer<T> handler) {
		ClientPlayNetworking.registerGlobalReceiver(channel, (mc, listener, buf, sender) -> {
			T m = read.apply(buf);
			mc.execute(() -> handler.accept(m));
		});
	}

	@Override
	public void onInitializeClient() {
		PseudoQuarkClient.keys().forEach(KeyBindingHelper::registerKeyBinding);
		Renderers.entities(new Renderers.EntityRegistrar() {
			@Override
			public <T extends Entity> void add(EntityType<T> type, BiFunction<EntityRenderDispatcher, ItemRenderer, EntityRenderer<? super T>> renderer) {
				EntityRendererRegistry.INSTANCE.register(type, (dispatcher, c) -> (EntityRenderer<? extends Entity>) renderer.apply(dispatcher, c.getItemRenderer()));
			}
		});
		Renderers.layers(BlockRenderLayerMap.INSTANCE::putBlock);
		Renderers.colours(ColorProviderRegistry.BLOCK::register);
		ModelLoadingRegistry.INSTANCE.registerModelProvider((manager, out) -> {
			out.accept(Renderers.FRAME);
			out.accept(Renderers.FRAME_MAP);
		});
		ItemLooks.init(ColorProviderRegistry.ITEM::register);
		Renderers.chests((item, be) -> BuiltinItemRendererRegistry.INSTANCE.register(item, (stack, mode, pose, out, light, overlay) ->
			net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher.instance.renderItem(be.get(), pose, out, light, overlay)));
		ClientSpriteRegistryCallback.event(net.minecraft.client.renderer.Sheets.CHEST_SHEET).register((sheet, sprites) -> Renderers.chestSprites(sprites::register));
		ItemTooltipCallback.EVENT.register(Tooltips::lines);
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			ScreenHooks.opened(screen, Screens.getButtons(screen)::add);
			ScreenEvents.beforeRender(screen).register((s, g, x, y, t) -> ScreenHooks.beforeDraw(s));
			ScreenEvents.afterRender(screen).register((s, g, x, y, t) -> ScreenHooks.afterDraw(s, new Draw(g)));
			ScreenEvents.remove(screen).register(ScreenHooks::closed);
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scan, mods) -> !ScreenHooks.key(s, key, scan));
			ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) -> !ScreenHooks.mouse(s, button));
		});
		PseudoQuarkClient.commands(ClientCommandManager.DISPATCHER);
		ClientTickEvents.END_CLIENT_TICK.register(PseudoQuarkClient::tick);
		receive(Net.State.ID, Net.State::new, PseudoQuarkClient::onState);
		receive(Net.Emote.ID, Net.Emote::new, PseudoQuarkClient::onEmote);
		receive(Net.FrameColor.ID, Net.FrameColor::new, PseudoQuarkClient::onFrameColor);
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(PseudoQuarkClient::disconnected));
	}
}
