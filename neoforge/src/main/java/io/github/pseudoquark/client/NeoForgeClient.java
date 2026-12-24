package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(value = PseudoQuark.ID, dist = Dist.CLIENT)
public final class NeoForgeClient {
	public NeoForgeClient(IEventBus mod) {
		mod.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
			Renderers.entities(new Renderers.EntityRegistrar() {
				@Override
				public <T extends Entity> void add(EntityType<T> type, EntityRendererProvider<T> renderer) {
					e.registerEntityRenderer(type, renderer);
				}
			});
			Renderers.layers((block, type) -> {
				net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(block, type);
				// the loader keeps a table of its own for chunks; items and moving blocks still read this one
				io.github.pseudoquark.client.mixin.BlockLayerAccess.pseudoquark$layers().put(block, type);
			});
			// the table of sign textures may have been filled before our woods were known
			for (String wood : new String[]{"ashen", "azalea", "trumpet"}) net.minecraft.client.renderer.Sheets.addWoodType(((net.minecraft.world.level.block.SignBlock) Content.block(wood + "_sign")).type());
			ItemLooks.init();
		});
		mod.addListener(RegisterKeyMappingsEvent.class, e -> PseudoQuarkClient.keys().forEach(e::register));
		mod.addListener(RegisterColorHandlersEvent.Block.class, e -> Renderers.colours((tints, block) -> e.register(tints, block)));
		mod.addListener(ModelEvent.RegisterAdditional.class, e -> {
			e.register(Renderers.FRAME);
			e.register(Renderers.FRAME_MAP);
		});
		mod.addListener(RegisterClientTooltipComponentFactoriesEvent.class, e -> e.register(Tooltips.Picture.class, Tooltips::view));
		mod.addListener(RegisterGuiLayersEvent.class, e -> {
			e.registerAbove(VanillaGuiLayers.HOTBAR, PseudoQuark.id("usage_ticker"), (g, t) -> PqHud.ticker(g));
			e.registerAbove(VanillaGuiLayers.HOTBAR, PseudoQuark.id("hotbar_rows"), (g, t) -> PqHud.hotbarRows(g));
			e.registerAbove(VanillaGuiLayers.ARMOR_LEVEL, PseudoQuark.id("elytra"), (g, t) -> PqHud.elytra(g));
			e.registerAbove(VanillaGuiLayers.CROSSHAIR, PseudoQuark.id("crosshair"), (g, t) -> PqHud.aroundCrosshair(g));
		});
		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener(ItemTooltipEvent.class, e -> Tooltips.lines(e.getItemStack(), e.getContext(), e.getFlags(), e.getToolTip()));
		game.addListener(ScreenEvent.Init.Post.class, e -> ScreenHooks.opened(e.getScreen(), e::addListener));
		game.addListener(ScreenEvent.Render.Pre.class, e -> ScreenHooks.beforeDraw(e.getScreen()));
		game.addListener(ScreenEvent.Render.Post.class, e -> ScreenHooks.afterDraw(e.getScreen(), e.getGuiGraphics()));
		game.addListener(ScreenEvent.Closing.class, e -> ScreenHooks.closed(e.getScreen()));
		game.addListener(ScreenEvent.KeyPressed.Pre.class, e -> {
			if (ScreenHooks.key(e.getScreen(), e.getKeyCode(), e.getScanCode())) e.setCanceled(true);
		});
		game.addListener(ScreenEvent.MouseButtonPressed.Pre.class, e -> {
			if (ScreenHooks.mouse(e.getScreen(), e.getButton())) e.setCanceled(true);
		});
		game.addListener(RegisterClientCommandsEvent.class, e -> PseudoQuarkClient.commands(e.getDispatcher()));
		game.addListener(ClientTickEvent.Post.class, e -> PseudoQuarkClient.tick(Minecraft.getInstance()));
		game.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> Minecraft.getInstance().execute(PseudoQuarkClient::disconnected));
	}
}
