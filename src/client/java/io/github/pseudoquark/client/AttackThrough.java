package io.github.pseudoquark.client;

import io.github.pseudoquark.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Hitting what stands behind grass. The server sees an ordinary attack and applies its ordinary checks. */
public final class AttackThrough {
	private static final String ID = "attack_through_plants";

	private AttackThrough() {}

	/** Null when the click is meant for whatever is under the crosshair. */
	public static EntityHitResult find(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || p.isSpectator() || !Features.on(ID) || !(mc.hitResult instanceof BlockHitResult) || mc.hitResult.getType() != HitResult.Type.BLOCK) return null;
		BlockHitResult plant = (BlockHitResult) mc.hitResult;
		BlockState state = mc.level.getBlockState(plant.getBlockPos());
		Block b = state.getBlock();
		if (!(b instanceof BushBlock || b instanceof BonemealableBlock || b instanceof VineBlock) || !state.getCollisionShape(mc.level, plant.getBlockPos()).isEmpty()) return null;
		if (Features.opt(ID, "weapon_only") != 0 && !weapon(p.getMainHandItem())) return null;
		double reach = p.entityInteractionRange();
		Vec3 eye = p.getEyePosition(1), to = eye.add(p.getViewVector(1).scale(reach));
		// walls still protect what is behind them
		to = mc.level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, to, new AABB(eye, to).inflate(1), e -> !e.isSpectator() && e.isPickable() && e instanceof LivingEntity && !(e instanceof ArmorStand), eye.distanceToSqr(to));
		return hit != null && wanted(hit.getEntity()) ? hit : null;
	}

	public static boolean weapon(ItemStack s) {
		return s.is(ItemTags.SWORDS) && Features.opt(ID, "sword") != 0
			|| s.is(ItemTags.AXES) && Features.opt(ID, "axe") != 0
			|| s.getItem() instanceof TridentItem && Features.opt(ID, "trident") != 0
			|| s.getItem() instanceof MaceItem && Features.opt(ID, "mace") != 0;
	}

	public static boolean wanted(Entity e) {
		String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
		if (lists("ignore", id)) return false;
		if (lists("allow", id)) return true;
		if (Features.opt(ID, "hostile_only") != 0 && !(e instanceof Enemy)) return false;
		return Features.opt(ID, "ignore_passive") == 0 || !passive(e);
	}

	private static boolean passive(Entity e) {
		if (e instanceof Enemy || e instanceof Player) return false;
		return !(e instanceof NeutralMob) || e instanceof TamableAnimal && ((TamableAnimal) e).isTame();
	}

	private static String[] ids(String list) {
		return list.trim().split("[\\s,;]+");
	}

	private static boolean lists(String option, String id) {
		for (String s : ids(Features.text(ID, option))) if (id.equals(s.contains(":") ? s : "minecraft:" + s)) return true;
		return false;
	}

	/** Whether every id in the list belongs to a creature of this game. */
	public static boolean known(String list) {
		for (String s : ids(list)) {
			if (s.isEmpty()) continue;
			ResourceLocation id = ResourceLocation.tryParse(s);
			if (id == null || !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return false;
		}
		return true;
	}
}
