package io.github.pseudoquark.client;

import net.minecraft.client.renderer.block.model.ItemTransforms;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.*;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import io.github.pseudoquark.hooks.ToolHooks;
import java.util.*;
import java.util.function.*;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class Renderers {
	/** The tinted item frame models, loaded next to the block models. */
	public static final ResourceLocation FRAME = PseudoQuark.id("block/tinted_item_frame"), FRAME_MAP = PseudoQuark.id("block/tinted_item_frame_map");

	private Renderers() {}

	private static class SeatRenderer extends EntityRenderer<SeatEntity> {
		SeatRenderer(EntityRenderDispatcher dispatcher, ItemRenderer items) {
			super(dispatcher);
		}

		@Override
		public ResourceLocation getTextureLocation(SeatEntity e) {
			return TextureAtlas.LOCATION_BLOCKS;
		}
	}

	private static class TorchArrowRenderer extends ArrowRenderer<TorchArrow> {
		TorchArrowRenderer(EntityRenderDispatcher dispatcher, ItemRenderer items) {
			super(dispatcher);
		}

		@Override
		public ResourceLocation getTextureLocation(TorchArrow e) {
			return PseudoQuark.id("textures/entity/torch_arrow.png");
		}
	}

	/** The thrown tool lies flat and spins. */
	private static class PickarangRenderer extends EntityRenderer<Pickarang> {
		private final ItemRenderer items;

		PickarangRenderer(EntityRenderDispatcher dispatcher, ItemRenderer items) {
			super(dispatcher);
			this.items = items;
		}

		@Override
		public ResourceLocation getTextureLocation(Pickarang e) {
			return TextureAtlas.LOCATION_BLOCKS;
		}

		@Override
		public void render(Pickarang e, float yaw, float partial, PoseStack pose, MultiBufferSource out, int light) {
			pose.pushPose();
			pose.translate(0, 0.2, 0);
			pose.mulPose(Vector3f.YP.rotationDegrees((e.tickCount + partial) * 40 % 360));
			pose.mulPose(Vector3f.XP.rotationDegrees(90));
			items.renderStatic(e.getItem(), ItemTransforms.TransformType.FIXED, light, OverlayTexture.NO_OVERLAY, pose, out);
			pose.popPose();
			super.render(e, yaw, partial, pose, out, light);
		}
	}

	/** Shows nothing but the item, as the entity counts as invisible; the glass itself only appears while the frame is empty. */
	private static class GlassFrameRenderer extends ItemFrameRenderer {
		private final ItemRenderer items;

		GlassFrameRenderer(EntityRenderDispatcher dispatcher, ItemRenderer items) {
			super(dispatcher, items);
			this.items = items;
		}

		@Override
		public void render(ItemFrame frame, float yaw, float partial, PoseStack pose, MultiBufferSource out, int light) {
			GlassItemFrame e = (GlassItemFrame) frame;
			if (e.isGlowing()) light = 0xF000F0;
			super.render(e, yaw, partial, pose, out, light);
			if (!e.getItem().isEmpty()) return;
			Vec3 at = getRenderOffset(e, partial);
			Direction d = e.getDirection();
			pose.pushPose();
			pose.translate(d.getStepX() * 0.46875 - at.x, d.getStepY() * 0.46875 - at.y, d.getStepZ() * 0.46875 - at.z);
			pose.mulPose(Vector3f.XP.rotationDegrees(e.xRot));
			pose.mulPose(Vector3f.YP.rotationDegrees(180 - e.yRot));
			pose.translate(0, 0, 0.5);
			pose.scale(0.5F, 0.5F, 0.5F);
			items.renderStatic(new ItemStack(Content.item(e.isGlowing() ? "glowing_glass_item_frame" : "glass_item_frame")), ItemTransforms.TransformType.FIXED, light, OverlayTexture.NO_OVERLAY, pose, out);
			pose.popPose();
		}
	}

	/** Our chests have no item model of their own; they are drawn like the block. */
	public static void chests(BiConsumer<Item, java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntity>> out) {
		for (JsonElement e : Features.readResource("pseudoquark_manifest.json")) {
			String id = e.getAsJsonObject().get("id").getAsString();
			if (Content.block(id) instanceof ChestBlock b) out.accept(Content.item(id), com.google.common.base.Suppliers.memoize(() -> {
				net.minecraft.world.level.block.entity.BlockEntity be = b.newBlockEntity(null);
				be.blockState = b.defaultBlockState();
				return be;
			}));
		}
	}

	/** This version only puts pictures on the sheet that it is told about. */
	public static void chestSprites(java.util.function.Consumer<ResourceLocation> out) {
		for (JsonElement e : Features.readResource("pseudoquark_manifest.json")) {
			String id = e.getAsJsonObject().get("id").getAsString();
			if (Content.block(id) instanceof ChestBlock) for (String part : new String[]{"", "_left", "_right"}) out.accept(PseudoQuark.id("entity/chest/" + id + part));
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
				case "minecraft:grass" -> (state, l, p, i) -> l == null || p == null ? GrassColor.get(0.5, 1) : BiomeColors.getAverageGrassColor(l, p);
				case "minecraft:spruce_leaves" -> (state, l, p, i) -> FoliageColor.getEvergreenColor();
				case "minecraft:birch_leaves" -> (state, l, p, i) -> FoliageColor.getBirchColor();
				default -> (state, l, p, i) -> l == null || p == null ? FoliageColor.getDefaultColor() : BiomeColors.getAverageFoliageColor(l, p);
			};
			out.accept(tint, Content.block(o.get("id").getAsString()));
		}
	}

	/** Blocks are drawn solid in this version unless the game is told otherwise. */
	public static void layers(BiConsumer<Block, RenderType> out) {
		JsonObject o = Features.readResource("pseudoquark_layers.json").get(0).getAsJsonObject();
		o.getAsJsonArray("cutout").forEach(e -> out.accept(Content.block(e.getAsString()), RenderType.cutout()));
		o.getAsJsonArray("translucent").forEach(e -> out.accept(Content.block(e.getAsString()), RenderType.translucent()));
	}

	/** Null for the boats of the game itself. */
	public static ResourceLocation boatTexture(net.minecraft.world.entity.vehicle.Boat b) {
		if (!PqEntities.BOATS.containsValue(b.getType())) return null;
		String id = PqBoat.id(b);
		boolean chest = id.endsWith("_chest_boat");
		return PseudoQuark.id("textures/entity/" + (chest ? "chest_boat/" : "boat/") + id.substring(0, id.length() - (chest ? 11 : 5)) + ".png");
	}

	private static class OwnBoatRenderer extends BoatRenderer {
		OwnBoatRenderer(EntityRenderDispatcher dispatcher) {
			super(dispatcher);
		}

		@Override
		public ResourceLocation getTextureLocation(net.minecraft.world.entity.vehicle.Boat b) {
			return boatTexture(b);
		}
	}

	public interface EntityRegistrar {
		<T extends net.minecraft.world.entity.Entity> void add(net.minecraft.world.entity.EntityType<T> type, BiFunction<EntityRenderDispatcher, ItemRenderer, EntityRenderer<? super T>> renderer);
	}

	public static void entities(EntityRegistrar out) {
		out.add(PqEntities.SEAT, SeatRenderer::new);
		out.add(PqEntities.GRAVISAND, (dispatcher, items) -> new FallingBlockRenderer(dispatcher));
		out.add(PqEntities.TORCH_ARROW, TorchArrowRenderer::new);
		out.add(PqEntities.PICKARANG, PickarangRenderer::new);
		out.add(PqEntities.GLASS_FRAME, GlassFrameRenderer::new);
		PqEntities.BOATS.forEach((id, type) -> out.add(type, (dispatcher, items) -> new OwnBoatRenderer(dispatcher)));
	}
}
