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

public class StoolBlock extends Block {
	public static final BooleanProperty COVERED = BooleanProperty.create("covered");
	private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 6, 0, 16, 9, 16), Block.box(1, 0, 1, 4, 6, 4), Block.box(12, 0, 1, 15, 6, 4), Block.box(1, 0, 12, 4, 6, 15), Block.box(12, 0, 12, 15, 6, 15));

	public StoolBlock(BlockBehaviour.Properties p) {
		super(p);
		registerDefaultState(defaultBlockState().setValue(COVERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(COVERED);
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return SHAPE;
	}

	private static boolean covers(BlockGetter l, BlockPos above, BlockState s) {
		return s.isFaceSturdy(l, above, Direction.DOWN, SupportType.CENTER);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext c) {
		BlockPos up = c.getClickedPos().above();
		return defaultBlockState().setValue(COVERED, covers(c.getLevel(), up, c.getLevel().getBlockState(up)));
	}

	@Override
	protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos pos, Direction d, BlockPos np, BlockState ns, RandomSource r) {
		return d == Direction.UP ? s.setValue(COVERED, covers(l, np, ns)) : s;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player player, BlockHitResult hit) {
		if (s.getValue(COVERED) || player.isSecondaryUseActive() || player.isPassenger() || !Features.on("stools")) return InteractionResult.PASS;
		if (l instanceof ServerLevel server) {
			if (!l.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) return InteractionResult.CONSUME;
			SeatEntity seat = new SeatEntity(PqEntities.SEAT, l);
			seat.setPos(pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5);
			if (!server.addFreshEntity(seat)) return InteractionResult.FAIL;
			if (!player.startRiding(seat)) {
				seat.discard();
				return InteractionResult.FAIL;
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isPathfindable(BlockState s, PathComputationType t) {
		return false;
	}
}
