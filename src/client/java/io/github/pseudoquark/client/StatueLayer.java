package io.github.pseudoquark.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.armorstand.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.component.ResolvableProfile;

/** An armour stand wearing a player head with Curse of Binding looks like that player. */
public class StatueLayer extends RenderLayer<ArmorStandRenderState, ArmorStandArmorModel> {
	public static final RenderStateDataKey<ResolvableProfile> KEY = RenderStateDataKey.create(() -> "pseudoquark statue");
	private final ArmorStandArmorModel wide, slim;
	private final PlayerSkinRenderCache skins;

	public StatueLayer(RenderLayerParent<ArmorStandRenderState, ArmorStandArmorModel> parent, EntityRendererProvider.Context c) {
		super(parent);
		wide = new ArmorStandArmorModel(c.bakeLayer(ModelLayers.PLAYER));
		slim = new ArmorStandArmorModel(c.bakeLayer(ModelLayers.PLAYER_SLIM));
		skins = c.getPlayerSkinRenderCache();
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector out, int light, ArmorStandRenderState state, float yRot, float xRot) {
		ResolvableProfile profile = state.getData(KEY);
		if (profile == null) return;
		PlayerSkin skin = skins.getOrDefault(profile).playerSkin();
		out.submitModel(skin.model() == PlayerModelType.SLIM ? slim : wide, state, pose, RenderTypes.entityTranslucent(skin.body().texturePath()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
	}
}
