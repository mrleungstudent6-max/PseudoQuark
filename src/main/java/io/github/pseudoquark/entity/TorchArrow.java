package io.github.pseudoquark.entity;

import io.github.pseudoquark.Content;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class TorchArrow extends AbstractArrow {
	public TorchArrow(EntityType<? extends TorchArrow> type, Level level) {
		super(type, level);
	}

	public TorchArrow(Level level, LivingEntity owner, ItemStack pickup) {
		super(PqEntities.TORCH_ARROW, owner, level);
	}

	public TorchArrow(Level level, double x, double y, double z, ItemStack pickup) {
		super(PqEntities.TORCH_ARROW, x, y, z, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (level.isClientSide() && !inGround) level.addParticle(ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 0, 0, 0);
	}

	@Override
	protected void doPostHurtEffects(LivingEntity mob) {
		mob.setSecondsOnFire(5);
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		if (level instanceof ServerLevel server) {
			BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
			Direction d = hit.getDirection();
			BlockState torch = d.getAxis().isHorizontal() ? Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, d) : Blocks.TORCH.defaultBlockState();
			if (d != Direction.DOWN && server.getBlockState(pos).getMaterial().isReplaceable() && server.getFluidState(pos).isEmpty() && torch.canSurvive(server, pos) && (getOwner() instanceof Player p ? server.mayInteract(p, pos) : getOwner() == null || server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))) {
				server.setBlockAndUpdate(pos, torch);
				playSound(net.minecraft.sounds.SoundEvents.FLINTANDSTEEL_USE, 0.6F, 1);
				remove();
				return;
			}
		}
		super.onHitBlock(hit);
	}

	@Override
	protected ItemStack getPickupItem() {
		return new ItemStack(Content.item("torch_arrow"));
	}
}
