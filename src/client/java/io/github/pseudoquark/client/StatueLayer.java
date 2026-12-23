package io.github.pseudoquark.client;

import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.resources.DefaultPlayerSkin;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.Items;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.nbt.Tag;
import java.util.UUID;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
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
	public static @Nullable GameProfile of(LivingEntity e) {
		if (!(e instanceof ArmorStand) || !Features.on("uses_for_curses")) return null;
		ItemStack head = e.getItemBySlot(EquipmentSlot.HEAD);
		CompoundTag t = head.is(Items.PLAYER_HEAD) ? head.getTag() : null;
		if (t == null || !EnchantmentHelper.hasBindingCurse(head)) return null;
		if (t.contains(PlayerHeadItem.TAG_SKULL_OWNER, Tag.TAG_COMPOUND)) return NbtUtils.readGameProfile(t.getCompound(PlayerHeadItem.TAG_SKULL_OWNER));
		// a name the server has not looked up yet
		String name = t.getString(PlayerHeadItem.TAG_SKULL_OWNER);
		return name.isBlank() ? null : new GameProfile(null, name);
	}

	private static void turn(ModelPart part, ModelPart outer, Rotations r) {
		part.setRotation((float) Math.toRadians(r.getX()), (float) Math.toRadians(r.getY()), (float) Math.toRadians(r.getZ()));
		outer.copyFrom(part);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource out, int light, ArmorStand stand, float walk, float speed, float partial, float age, float yaw, float pitch) {
		GameProfile profile = of(stand);
		if (profile == null) return;
		SkinManager skins = Minecraft.getInstance().getSkinManager();
		MinecraftProfileTexture own = skins.getInsecureSkinInformation(profile).get(MinecraftProfileTexture.Type.SKIN);
		UUID id = net.minecraft.core.UUIDUtil.getOrCreatePlayerUUID(profile);
		ResourceLocation skin = own != null ? skins.registerTexture(own, MinecraftProfileTexture.Type.SKIN) : DefaultPlayerSkin.getDefaultSkin(id);
		PlayerModel<ArmorStand> m = "slim".equals(own != null ? own.getMetadata("model") : DefaultPlayerSkin.getSkinModelName(id)) ? slim : wide;
		m.young = stand.isBaby();
		turn(m.head, m.hat, stand.getHeadPose());
		turn(m.body, m.jacket, stand.getBodyPose());
		turn(m.leftArm, m.leftSleeve, stand.getLeftArmPose());
		turn(m.rightArm, m.rightSleeve, stand.getRightArmPose());
		turn(m.leftLeg, m.leftPants, stand.getLeftLegPose());
		turn(m.rightLeg, m.rightPants, stand.getRightLegPose());
		m.renderToBuffer(pose, out.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
	}
}
