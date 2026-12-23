package io.github.pseudoquark.entity;

import io.github.pseudoquark.block.StoolBlock;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;

/** Invisible mount for stools. Moves along when its stool is pushed by a piston. */
public class SeatEntity extends Entity {
	public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	public void tick() {
		super.tick();
		if (level.isClientSide()) return;
		BlockState s = level.getBlockState(blockPosition());
		if (!isVehicle() || !(s.getBlock() instanceof StoolBlock) && !s.is(Blocks.MOVING_PISTON)) discard();
	}

	@Override
	protected void defineSynchedData() {}

	@Override
	public Packet<?> getAddEntityPacket() {
		return new ClientboundAddEntityPacket(this);
	}

	@Override
	public boolean hurt(DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag in) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag out) {}
}
