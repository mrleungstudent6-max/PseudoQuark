package io.github.pseudoquark.block;

import net.minecraft.world.entity.player.Player;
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

/** Upright half block; TYPE names the side of the cell it occupies. */
public class VerticalSlabBlock extends Block implements SimpleWaterloggedBlock {
	public enum Type implements StringRepresentable {
		NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST), DOUBLE(null);

		public final @Nullable Direction side;

		Type(@Nullable Direction side) {
			this.side = side;
		}

		public static Type of(Direction d) {
			return switch (d) {
				case EAST -> EAST;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				default -> NORTH;
			};
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Type> TYPE = EnumProperty.create("type", Type.class);
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final Map<Type, VoxelShape> SHAPES = Map.of(Type.NORTH, Block.box(0, 0, 0, 16, 16, 8), Type.SOUTH, Block.box(0, 0, 8, 16, 16, 16), Type.WEST, Block.box(0, 0, 0, 8, 16, 16), Type.EAST, Block.box(8, 0, 0, 16, 16, 16), Type.DOUBLE, Shapes.block());

	public VerticalSlabBlock(BlockBehaviour.Properties p) {
		super(p);
		registerDefaultState(defaultBlockState().setValue(TYPE, Type.NORTH).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(TYPE, WATERLOGGED);
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState s) {
		return s.getValue(TYPE) != Type.DOUBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return SHAPES.get(s.getValue(TYPE));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext c) {
		BlockPos pos = c.getClickedPos();
		BlockState old = c.getLevel().getBlockState(pos);
		if (old.is(this)) return old.setValue(TYPE, Type.DOUBLE).setValue(WATERLOGGED, false);
		Direction side;
		if (c.getClickedFace().getAxis().isHorizontal()) {
			side = c.getClickedFace().getOpposite();
		} else {
			double x = c.getClickLocation().x - pos.getX() - 0.5, z = c.getClickLocation().z - pos.getZ() - 0.5;
			side = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH);
		}
		return defaultBlockState().setValue(TYPE, Type.of(side)).setValue(WATERLOGGED, c.getLevel().getFluidState(pos).isSourceOfType(Fluids.WATER));
	}

	@Override
	protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) {
		Direction side = s.getValue(TYPE).side;
		if (side == null || !c.getItemInHand().is(asItem())) return false;
		if (c.replacingClickedOnBlock()) return c.getClickedFace() == side.getOpposite();
		Vec3 v = c.getClickLocation().subtract(Vec3.atCenterOf(c.getClickedPos()));
		return v.dot(side.getUnitVec3()) < 0;
	}

	@Override
	protected FluidState getFluidState(BlockState s) {
		return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
	}

	@Override
	public boolean canPlaceLiquid(@Nullable Player user, BlockGetter l, BlockPos pos, BlockState s, Fluid f) {
		return s.getValue(TYPE) != Type.DOUBLE && SimpleWaterloggedBlock.super.canPlaceLiquid(user, l, pos, s, f);
	}

	@Override
	protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos pos, Direction d, BlockPos np, BlockState ns, RandomSource r) {
		if (s.getValue(WATERLOGGED)) t.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
		return super.updateShape(s, l, t, pos, d, np, ns, r);
	}

	@Override
	protected BlockState rotate(BlockState s, Rotation r) {
		Direction d = s.getValue(TYPE).side;
		return d == null ? s : s.setValue(TYPE, Type.of(r.rotate(d)));
	}

	@Override
	protected BlockState mirror(BlockState s, Mirror m) {
		Direction d = s.getValue(TYPE).side;
		return d == null ? s : s.setValue(TYPE, Type.of(m.mirror(d)));
	}
}
