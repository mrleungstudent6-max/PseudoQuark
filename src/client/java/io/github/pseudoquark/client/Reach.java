package io.github.pseudoquark.client;

import io.github.pseudoquark.item.ItemData;
import io.github.pseudoquark.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** Placing against the hidden side of the block you stand on. The server sees an ordinary click and applies its ordinary checks. */
public final class Reach {
	private Reach() {}

	public static BlockHitResult find(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || p.isSpectator() || !p.isOnGround() || !Features.on("reacharound_placing") || mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) return null;
		if (!(p.getMainHandItem().getItem() instanceof BlockItem) && !(p.getOffhandItem().getItem() instanceof BlockItem)) return null;
		BlockPos on = p.getOnPos();
		if (mc.level.getBlockState(on).getMaterial().isReplaceable()) return null;
		Vec3 eye = p.getEyePosition(1), to = eye.add(p.getLookAngle().scale(ItemData.reach(p)));
		for (Direction d : new Direction[]{p.getDirection(), Direction.DOWN}) {
			BlockPos at = on.relative(d);
			if (!mc.level.getBlockState(at).getMaterial().isReplaceable() || !new AABB(at).clip(eye, to).isPresent()) continue;
			return new BlockHitResult(Vec3.atCenterOf(on).add(d.getStepX() * 0.5, d.getStepY() * 0.5, d.getStepZ() * 0.5), d, on, false);
		}
		return null;
	}
}
