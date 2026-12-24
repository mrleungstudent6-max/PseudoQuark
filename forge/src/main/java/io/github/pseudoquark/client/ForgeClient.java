package io.github.pseudoquark.client;

import io.github.pseudoquark.*;
import io.github.pseudoquark.platform.EntityData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.*;

public final class ForgeClient {
	private ForgeClient() {}

	public static void apply(EntityData<?> d) {
		d.apply(Minecraft.getInstance().level);
	}

	public static void init(IEventBus mod) {
		mod.addListener(EventPriority.NORMAL, false, EntityRenderersEvent.RegisterRenderers.class, e -> {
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
		mod.addListener(EventPriority.NORMAL, false, RegisterKeyMappingsEvent.class, e -> PseudoQuarkClient.keys().forEach(e::register));
		mod.addListener(EventPriority.NORMAL, false, RegisterColorHandlersEvent.Block.class, e -> Renderers.colours((tints, block) -> e.register(tints, block)));
		mod.addListener(EventPriority.NORMAL, false, ModelEvent.RegisterModelStateDefinitions.class, e -> e.register(ClientPlatform.FRAME, ClientPlatform.FRAMES));
		mod.addListener(EventPriority.NORMAL, false, RegisterClientTooltipComponentFactoriesEvent.class, e -> e.register(Tooltips.Picture.class, Tooltips::view));
		mod.addListener(EventPriority.NORMAL, false, AddGuiOverlayLayersEvent.class, e -> {
			ForgeLayeredDraw d = e.getLayeredDraw();
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("usage_ticker"), ForgeLayeredDraw.HOTBAR, (g, t) -> PqHud.ticker(g));
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("hotbar_rows"), ForgeLayeredDraw.HOTBAR, (g, t) -> PqHud.hotbarRows(g));
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("elytra"), ForgeLayeredDraw.HOTBAR, (g, t) -> PqHud.elytra(g));
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("crosshair"), ForgeLayeredDraw.CROSSHAIR, (g, t) -> PqHud.aroundCrosshair(g));
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ItemTooltipEvent.class, e -> Tooltips.lines(e.getItemStack(), net.minecraft.world.item.Item.TooltipContext.EMPTY, e.getFlags(), e.getToolTip()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Init.Post.class, e -> ScreenHooks.opened(e.getScreen(), e::addListener));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Render.Pre.class, e -> {
			ScreenHooks.beforeDraw(e.getScreen());
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Render.Post.class, e -> ScreenHooks.afterDraw(e.getScreen(), e.getGuiGraphics()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Closing.class, e -> ScreenHooks.closed(e.getScreen()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.KeyPressed.Pre.class, e -> {
			if (ScreenHooks.key(e.getScreen(), e.getKeyCode(), e.getScanCode())) e.setCanceled(true);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.MouseButtonPressed.Pre.class, e -> {
			if (ScreenHooks.mouse(e.getScreen(), e.getButton())) e.setCanceled(true);
		});
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RegisterClientCommandsEvent.class, e -> PseudoQuarkClient.commands(e.getDispatcher()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.Post.class, e -> PseudoQuarkClient.tick(Minecraft.getInstance()));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class, e -> Minecraft.getInstance().execute(PseudoQuarkClient::disconnected));
	}
}
