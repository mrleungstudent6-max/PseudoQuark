package io.github.pseudoquark.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Falling block with the sign of gravity flipped. */
public class RisingBlockEntity extends FallingBlockEntity {
	public RisingBlockEntity(EntityType<? extends FallingBlockEntity> type, Level level) {
		super(type, level);
	}

	/** Clients learn it from the packet that announces the entity. */
	public void setState(BlockState s) {
		blockState = s;
	}

	public static void rise(ServerLevel level, BlockPos pos, BlockState state) {
		RisingBlockEntity e = new RisingBlockEntity(PqEntities.GRAVISAND, level);
		e.blockState = state;
		e.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		e.setDeltaMovement(Vec3.ZERO);
		e.xo = e.getX();
		e.yo = e.getY();
		e.zo = e.getZ();
		e.setStartPos(e.blockPosition());
		e.time = 1;
		level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), 3);
		level.addFreshEntity(e);
	}

	@Override
	public void tick() {
		time++;
		setDeltaMovement(0, Math.min(0.9, getDeltaMovement().y + 0.04), 0);
		move(MoverType.SELF, getDeltaMovement());
		if (!(level instanceof ServerLevel server)) return;
		if (verticalCollision || getY() >= server.getMaxBuildHeight() - 1) {
			BlockPos pos = new BlockPos(getX(), getY() + 0.1, getZ());
			if (getY() < server.getMaxBuildHeight() && server.getBlockState(pos).getMaterial().isReplaceable()) server.setBlockAndUpdate(pos, getBlockState());
			else spawnAtLocation(getBlockState().getBlock());
			remove();
		} else if (time > 600) {
			spawnAtLocation(getBlockState().getBlock());
			remove();
		}
	}
}
