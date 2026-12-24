package io.github.pseudoquark.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import io.github.pseudoquark.hooks.ToolHooks;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class Renderers {
	public static final StateKey<String> CHEST = new StateKey<>();
	public static final StateKey<List<ToolHooks.Beam>> BEAMS = new StateKey<>();
	public static final StateKey<Integer> ANIMAL = new StateKey<>();
	/** The dye on an item frame. */
	public static final StateKey<Integer> DYE = new StateKey<>();
	/** The tinted item frame models, loaded next to the block models. */
	public static final Identifier FRAME = PseudoQuark.id("block/tinted_item_frame"), FRAME_MAP = PseudoQuark.id("block/tinted_item_frame_map");

	private Renderers() {}

	private static class SeatRenderer extends EntityRenderer<SeatEntity, EntityRenderState> {
		SeatRenderer(EntityRendererProvider.Context c) {
			super(c);
		}

		@Override
		public EntityRenderState createRenderState() {
			return new EntityRenderState();
		}
	}

	private static class TorchArrowRenderer extends ArrowRenderer<TorchArrow, ArrowRenderState> {
		TorchArrowRenderer(EntityRendererProvider.Context c) {
			super(c);
		}

		@Override
		protected Identifier getTextureLocation(ArrowRenderState s) {
			return PseudoQuark.id("textures/entity/torch_arrow.png");
		}

		@Override
		public ArrowRenderState createRenderState() {
			return new ArrowRenderState();
		}
	}

	private static class SpinningState extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
	}

	/** The thrown tool lies flat and spins. */
	private static class PickarangRenderer extends EntityRenderer<Pickarang, SpinningState> {
		private final ItemModelResolver items;

		PickarangRenderer(EntityRendererProvider.Context c) {
			super(c);
			items = c.getItemModelResolver();
		}

		@Override
		public SpinningState createRenderState() {
			return new SpinningState();
		}

		@Override
		public void extractRenderState(Pickarang e, SpinningState s, float partial) {
			super.extractRenderState(e, s, partial);
			items.updateForNonLiving(s.item, ((ItemSupplier) e).getItem(), ItemDisplayContext.FIXED, e);
		}

		@Override
		public void submit(SpinningState s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
			pose.pushPose();
			pose.translate(0, 0.2, 0);
			pose.mulPose(Axis.YP.rotationDegrees(s.ageInTicks * 40 % 360));
			pose.mulPose(Axis.XP.rotationDegrees(90));
			s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
			pose.popPose();
			super.submit(s, pose, out, camera);
		}
	}

	/** Shows nothing but the item; the glass itself only appears while the frame is empty. */
	private static class GlassFrameRenderer extends ItemFrameRenderer<GlassItemFrame> {
		private final ItemModelResolver items;

		GlassFrameRenderer(EntityRendererProvider.Context c) {
			super(c);
			items = c.getItemModelResolver();
		}

		@Override
		public void extractRenderState(GlassItemFrame e, ItemFrameRenderState s, float partial) {
			super.extractRenderState(e, s, partial);
			s.isGlowFrame = e.isGlowing();
			s.isInvisible = true;
			if (e.getItem().isEmpty()) {
				items.updateForNonLiving(s.item, new ItemStack(Content.item(e.isGlowing() ? "glowing_glass_item_frame" : "glass_item_frame")), ItemDisplayContext.FIXED, e);
				s.rotation = 0;
			}
		}
	}

	private static int shade(int rgb, BlockPos pos) {
		// slight, position based variation keeps large canopies from looking flat
		float k = 0.94F + 0.06F * ((pos.getX() * 31 + pos.getY() * 17 + pos.getZ() * 13 & 7) / 7F);
		return 0xFF000000 | (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
	}

	public static void colours(BiConsumer<BlockColor, Block> out) {
		for (JsonElement e : Features.readResource("pseudoquark_manifest.json")) {
			JsonObject o = e.getAsJsonObject();
			if (o.has("leafcolor")) {
				int rgb = Integer.parseInt(o.get("leafcolor").getAsString(), 16);
				out.accept((state, l, p, i) -> p == null ? 0xFF000000 | rgb : shade(rgb, p), Content.block(o.get("id").getAsString()));
			}
			if (!o.has("tintof") || o.get("tintof").isJsonNull()) continue;
			String of = o.get("tintof").getAsString();
			BlockColor tint = switch (of) {
				case "minecraft:short_grass" -> (state, l, p, i) -> l == null || p == null ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(l, p);
				case "minecraft:spruce_leaves" -> (state, l, p, i) -> FoliageColor.FOLIAGE_EVERGREEN;
				case "minecraft:birch_leaves" -> (state, l, p, i) -> FoliageColor.FOLIAGE_BIRCH;
				default -> (state, l, p, i) -> l == null || p == null ? FoliageColor.FOLIAGE_DEFAULT : BiomeColors.getAverageFoliageColor(l, p);
			};
			out.accept(tint, Content.block(o.get("id").getAsString()));
		}
	}

	public static void layers(BiConsumer<Block, ChunkSectionLayer> out) {
		JsonObject o = Features.readResource("pseudoquark_layers.json").get(0).getAsJsonObject();
		o.getAsJsonArray("cutout").forEach(e -> out.accept(Content.block(e.getAsString()), ChunkSectionLayer.CUTOUT));
		o.getAsJsonArray("translucent").forEach(e -> out.accept(Content.block(e.getAsString()), ChunkSectionLayer.TRANSLUCENT));
	}

	/** The game looks for the texture of a boat under the name of its model. */
	public static net.minecraft.client.model.geom.ModelLayerLocation boatLayer(String id) {
		boolean chest = id.endsWith("_chest_boat");
		return new net.minecraft.client.model.geom.ModelLayerLocation(PseudoQuark.id((chest ? "chest_boat/" : "boat/") + id.substring(0, id.length() - (chest ? 11 : 5))), "main");
	}

	public interface EntityRegistrar {
		<T extends net.minecraft.world.entity.Entity> void add(net.minecraft.world.entity.EntityType<T> type, EntityRendererProvider<T> renderer);
	}

	public static void entities(EntityRegistrar out) {
		out.add(PqEntities.SEAT, SeatRenderer::new);
		out.add(PqEntities.GRAVISAND, FallingBlockRenderer::new);
		out.add(PqEntities.TORCH_ARROW, TorchArrowRenderer::new);
		out.add(PqEntities.PICKARANG, PickarangRenderer::new);
		out.add(PqEntities.GLASS_FRAME, GlassFrameRenderer::new);
		PqEntities.BOATS.forEach((id, type) -> out.add(type, c -> new BoatRenderer(c, boatLayer(id))));
	}
}
