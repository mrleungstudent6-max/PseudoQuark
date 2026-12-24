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
import net.minecraftforge.eventbus.api.bus.BusGroup;

public final class ForgeClient {
	private ForgeClient() {}

	public static void apply(EntityData<?> d) {
		d.apply(Minecraft.getInstance().level);
	}

	public static void init(BusGroup mod) {
		EntityRenderersEvent.RegisterRenderers.BUS.addListener(e -> {
			Renderers.layers((block, layer) -> {
				net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(block, layer);
				// Forge keeps a table of its own for chunks; items and moving blocks still read this one
				io.github.pseudoquark.client.mixin.BlockLayerAccess.pseudoquark$layers().put(block, layer);
			});
			Renderers.entities(new Renderers.EntityRegistrar() {
				@Override
				public <T extends Entity> void add(EntityType<T> type, EntityRendererProvider<T> renderer) {
					e.registerEntityRenderer(type, renderer);
				}
			});
			// the table of sign textures may have been filled before our woods were known
			for (String wood : new String[]{"ashen", "azalea", "trumpet"}) net.minecraft.client.renderer.Sheets.addWoodType(((net.minecraft.world.level.block.SignBlock) Content.block(wood + "_sign")).type());
			ItemLooks.init();
		});
		RegisterKeyMappingsEvent.BUS.addListener(e -> PseudoQuarkClient.keys().forEach(e::register));
		RegisterColorHandlersEvent.Block.BUS.addListener(e -> Renderers.colours((tints, block) -> e.register(tints, block)));
		ModelEvent.RegisterModelStateDefinitions.BUS.addListener(e -> e.register(ClientPlatform.FRAME, ClientPlatform.FRAMES));
		RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(e -> e.register(Tooltips.Picture.class, Tooltips::view));
		AddGuiOverlayLayersEvent.BUS.addListener(e -> {
			ForgeLayeredDraw d = e.getLayeredDraw();
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("usage_ticker"), ForgeLayeredDraw.HOTBAR_AND_DECOS, (g, t) -> PqHud.ticker(g));
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("hotbar_rows"), ForgeLayeredDraw.HOTBAR_AND_DECOS, (g, t) -> PqHud.hotbarRows(g));
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("elytra"), ForgeLayeredDraw.HOTBAR_AND_DECOS, (g, t) -> PqHud.elytra(g));
			d.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, PseudoQuark.id("crosshair"), ForgeLayeredDraw.CROSSHAIR, (g, t) -> PqHud.aroundCrosshair(g));
		});
		ItemTooltipEvent.BUS.addListener(e -> Tooltips.lines(e.getItemStack(), net.minecraft.world.item.Item.TooltipContext.EMPTY, e.getFlags(), e.getToolTip()));
		ScreenEvent.Init.Post.BUS.addListener(e -> ScreenHooks.opened(e.getScreen(), e::addListener));
		ScreenEvent.Render.Pre.BUS.addListener(e -> {
			ScreenHooks.beforeDraw(e.getScreen());
		});
		ScreenEvent.Render.Post.BUS.addListener(e -> ScreenHooks.afterDraw(e.getScreen(), e.getGuiGraphics()));
		ScreenEvent.Closing.BUS.addListener(e -> ScreenHooks.closed(e.getScreen()));
		ScreenEvent.KeyPressed.Pre.BUS.addListener(e -> {
			return ScreenHooks.key(e.getScreen(), e.getInfo());
		});
		ScreenEvent.MouseButtonPressed.Pre.BUS.addListener(e -> {
			return ScreenHooks.mouse(e.getScreen(), e.getInfo());
		});
		RegisterClientCommandsEvent.BUS.addListener(e -> PseudoQuarkClient.commands(e.getDispatcher()));
		TickEvent.ClientTickEvent.Post.BUS.addListener(e -> PseudoQuarkClient.tick(Minecraft.getInstance()));
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(e -> Minecraft.getInstance().execute(PseudoQuarkClient::disconnected));
	}
}
