package io.github.pseudoquark.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.*;
import org.jetbrains.annotations.Nullable;

/** An armour stand wearing a player head with Curse of Binding looks like that player. */
public class StatueLayer extends RenderLayer<ArmorStand, ArmorStandArmorModel> {
	private final PlayerModel<ArmorStand> wide, slim;

	public StatueLayer(RenderLayerParent<ArmorStand, ArmorStandArmorModel> parent, EntityRendererProvider.Context c) {
		super(parent);
		wide = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false);
		slim = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
	}

	/** Whom the armour stand depicts, null for all others. */
	public static @Nullable ResolvableProfile of(LivingEntity e) {
		if (!(e instanceof ArmorStand) || !Features.on("uses_for_curses")) return null;
		ItemStack head = e.getItemBySlot(EquipmentSlot.HEAD);
		ResolvableProfile profile = head.get(DataComponents.PROFILE);
		return profile != null && EnchantmentHelper.has(head, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) ? profile : null;
	}

	private static void turn(ModelPart part, ModelPart outer, Rotations r) {
		part.setRotation((float) Math.toRadians(r.getX()), (float) Math.toRadians(r.getY()), (float) Math.toRadians(r.getZ()));
		outer.copyFrom(part);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource out, int light, ArmorStand stand, float walk, float speed, float partial, float age, float yaw, float pitch) {
		ResolvableProfile profile = of(stand);
		if (profile == null) return;
		PlayerSkin skin = Minecraft.getInstance().getSkinManager().getInsecureSkin(profile.gameProfile());
		PlayerModel<ArmorStand> m = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
		m.young = stand.isBaby();
		turn(m.head, m.hat, stand.getHeadPose());
		turn(m.body, m.jacket, stand.getBodyPose());
		turn(m.leftArm, m.leftSleeve, stand.getLeftArmPose());
		turn(m.rightArm, m.rightSleeve, stand.getRightArmPose());
		turn(m.leftLeg, m.leftPants, stand.getLeftLegPose());
		turn(m.rightLeg, m.rightPants, stand.getRightLegPose());
		m.renderToBuffer(pose, out.getBuffer(RenderType.entityTranslucent(skin.texture())), light, OverlayTexture.NO_OVERLAY);
	}
}
