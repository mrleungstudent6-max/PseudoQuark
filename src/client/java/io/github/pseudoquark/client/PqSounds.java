package io.github.pseudoquark.client;

import io.github.pseudoquark.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

public final class PqSounds {
	private PqSounds() {}

	/** Wool directly below the rail. */
	public static boolean onWool(Entity e) {
		if (!(e instanceof AbstractMinecart) || !Features.on("wool_shuts_up_minecarts")) return false;
		BlockPos p = e.blockPosition();
		return e.level().getBlockState(p.below()).is(BlockTags.WOOL) || e.level().getBlockState(p.below()).is(BlockTags.RAILS) && e.level().getBlockState(p.below(2)).is(BlockTags.WOOL);
	}
}
