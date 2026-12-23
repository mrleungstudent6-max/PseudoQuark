package io.github.pseudoquark.block;

import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import org.jetbrains.annotations.Nullable;

/** Emits 1-15 depending on how close a player's crosshair is to the centre of the face being looked at. */
public class EnderWatcherBlock extends Block implements EntityBlock {
	public static final IntegerProperty POWER = BlockStateProperties.POWER;

	public EnderWatcherBlock(BlockBehaviour.Properties p) {
		super(p);
		registerDefaultState(defaultBlockState().setValue(POWER, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(POWER);
	}

	@Override
	protected boolean isSignalSource(BlockState s) {
		return true;
	}

	@Override
	protected int getSignal(BlockState s, BlockGetter l, BlockPos pos, Direction asked) {
		return s.getValue(POWER);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
		return new Entity(pos, s);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
		return l.isClientSide() ? null : (level, pos, state, be) -> watch(level, pos, state);
	}

	/** Strength for a hit point on the block: 15 at the centre of the face, 1 at a corner. */
	public static int strength(BlockPos pos, BlockHitResult hit) {
		Vec3 v = hit.getLocation().subtract(Vec3.atCenterOf(pos));
		double a = 0, b = 0;
		switch (hit.getDirection().getAxis()) {
			case X -> { a = v.y; b = v.z; }
			case Y -> { a = v.x; b = v.z; }
			case Z -> { a = v.x; b = v.y; }
		}
		return Math.clamp(15 - (int) (Math.sqrt(a * a + b * b) / 0.7072 * 14.99), 1, 15);
	}

	private void watch(Level l, BlockPos pos, BlockState s) {
		int range = Features.opt("ender_watcher", "range"), best = 0;
		if (Features.on("ender_watcher")) {
			for (Player p : l.players()) {
				if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(pos)) > range * range) continue;
				BlockHitResult hit = l.clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getViewVector(1).scale(range)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
				if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) best = Math.max(best, strength(pos, hit));
			}
		}
		if (best != s.getValue(POWER)) l.setBlock(pos, s.setValue(POWER, best), 3);
	}

	public static class Entity extends BlockEntity {
		public Entity(BlockPos pos, BlockState s) {
			super(PqBlockEntities.ENDER_WATCHER, pos, s);
		}
	}
}
