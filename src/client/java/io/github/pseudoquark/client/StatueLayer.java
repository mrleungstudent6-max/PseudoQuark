package io.github.pseudoquark.client;

import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.ArmorStandArmorModel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.component.ResolvableProfile;

/** An armour stand wearing a player head with Curse of Binding looks like that player. */
public class StatueLayer extends RenderLayer<ArmorStandRenderState, ArmorStandArmorModel> {
	public static final StateKey<ResolvableProfile> KEY = new StateKey<>();
	private final ArmorStandArmorModel wide, slim;

	public StatueLayer(RenderLayerParent<ArmorStandRenderState, ArmorStandArmorModel> parent, EntityRendererProvider.Context c) {
		super(parent);
		wide = new ArmorStandArmorModel(c.bakeLayer(ModelLayers.PLAYER));
		slim = new ArmorStandArmorModel(c.bakeLayer(ModelLayers.PLAYER_SLIM));
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource out, int light, ArmorStandRenderState state, float yRot, float xRot) {
		ResolvableProfile profile = KEY.get(state);
		if (profile == null) return;
		PlayerSkin skin = Minecraft.getInstance().getSkinManager().getInsecureSkin(profile.gameProfile());
		ArmorStandArmorModel model = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
		model.setupAnim(state);
		model.renderToBuffer(pose, out.getBuffer(RenderType.entityTranslucent(skin.texture())), light, OverlayTexture.NO_OVERLAY);
	}
}
