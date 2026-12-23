package io.github.pseudoquark.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import io.github.pseudoquark.hooks.ToolHooks;
import java.util.*;
import net.fabricmc.fabric.api.client.model.loading.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class Renderers {
	public static final RenderStateDataKey<String> CHEST = RenderStateDataKey.create(() -> "pseudoquark chest");
	public static final RenderStateDataKey<List<ToolHooks.Beam>> BEAMS = RenderStateDataKey.create(() -> "pseudoquark beams");
	public static final RenderStateDataKey<Integer> ANIMAL = RenderStateDataKey.create(() -> "pseudoquark animal");
	public static final ExtraModelKey<BlockStateModel> FRAME = ExtraModelKey.create(() -> "pseudoquark frame"), FRAME_MAP = ExtraModelKey.create(() -> "pseudoquark map frame");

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
			pose.rotateDegrees(Axis.YP, s.ageInTicks * 40 % 360);
			pose.rotateDegrees(Axis.XP, 90);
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
			s.frameModel.clear();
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

	private static void colours() {
		for (JsonElement e : Features.readResource("pseudoquark_manifest.json")) {
			JsonObject o = e.getAsJsonObject();
			if (o.has("leafcolor")) {
				int rgb = Integer.parseInt(o.get("leafcolor").getAsString(), 16);
				BlockColorRegistry.register(List.of(new BlockTintSource() {
					@Override
					public int color(BlockState s) {
						return 0xFF000000 | rgb;
					}

					@Override
					public int colorInWorld(BlockState s, net.minecraft.client.renderer.block.BlockAndTintGetter l, BlockPos p) {
						return shade(rgb, p);
					}
				}), Content.block(o.get("id").getAsString()));
			}
			if (!o.has("tintof") || o.get("tintof").isJsonNull()) continue;
			String of = o.get("tintof").getAsString();
			BlockTintSource tint = switch (of) {
				case "minecraft:short_grass" -> BlockTintSources.grass();
				case "minecraft:spruce_leaves" -> BlockTintSources.constant(0xFF619961);
				case "minecraft:birch_leaves" -> BlockTintSources.constant(0xFF80A755);
				default -> BlockTintSources.foliage();
			};
			BlockColorRegistry.register(List.of(tint), Content.block(o.get("id").getAsString()));
		}
	}

	static void init() {
		EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, PqEntities.SEAT, SeatRenderer::new);
		EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, PqEntities.GRAVISAND, FallingBlockRenderer::new);
		EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, PqEntities.TORCH_ARROW, TorchArrowRenderer::new);
		EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, PqEntities.PICKARANG, PickarangRenderer::new);
		EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, PqEntities.GLASS_FRAME, GlassFrameRenderer::new);
		colours();
		ModelLoadingPlugin.register(c -> {
			c.addModel(FRAME, SimpleUnbakedExtraModel.blockStateModel(PseudoQuark.id("block/tinted_item_frame")));
			c.addModel(FRAME_MAP, SimpleUnbakedExtraModel.blockStateModel(PseudoQuark.id("block/tinted_item_frame_map")));
		});
		ItemLooks.init();
	}
}
