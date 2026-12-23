package io.github.pseudoquark.entity;

import io.github.pseudoquark.block.StoolBlock;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;

/** Invisible mount for stools. Moves along when its stool is pushed by a piston. */
public class SeatEntity extends Entity {
	public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) return;
		BlockState s = level().getBlockState(blockPosition());
		if (!isVehicle() || !(s.getBlock() instanceof StoolBlock) && !s.is(Blocks.MOVING_PISTON)) discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {}
}
