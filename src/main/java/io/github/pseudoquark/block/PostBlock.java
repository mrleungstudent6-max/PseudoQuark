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
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import org.jetbrains.annotations.Nullable;

/** Thin log. Grows a link towards chains and lanterns that point at it. */
public class PostBlock extends Block implements SimpleWaterloggedBlock {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Java8.map(Java8.entry(Direction.Axis.X, Block.box(0, 6, 6, 16, 10, 10)), Java8.entry(Direction.Axis.Y, Block.box(6, 0, 6, 10, 16, 10)), Java8.entry(Direction.Axis.Z, Block.box(6, 6, 0, 10, 10, 16)));

	public PostBlock(BlockBehaviour.Properties p) {
		super(p);
		BlockState s = defaultBlockState().setValue(AXIS, Direction.Axis.Y).setValue(WATERLOGGED, false);
		for (Direction d : Direction.values()) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), false);
		registerDefaultState(s);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(AXIS, WATERLOGGED, PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST, PipeBlock.UP, PipeBlock.DOWN);
	}

	@Override
	public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return SHAPES.get(s.getValue(AXIS));
	}

	private static boolean links(BlockState self, Direction d, BlockState n) {
		if (d.getAxis() == self.getValue(AXIS)) return false;
		if (n.getBlock() instanceof ChainBlock) return n.getValue(ChainBlock.AXIS) == d.getAxis();
		return d == Direction.DOWN && n.getBlock() instanceof Lantern && n.getValue(Lantern.HANGING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext c) {
		BlockState s = defaultBlockState().setValue(AXIS, c.getClickedFace().getAxis()).setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER);
		for (Direction d : Direction.values()) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), links(s, d, c.getLevel().getBlockState(c.getClickedPos().relative(d))));
		return s;
	}

	@Override
	public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos pos, BlockPos np) {
		if (s.getValue(WATERLOGGED)) l.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
		return s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), links(s, d, ns));
	}

	@Override
	public VoxelShape getBlockSupportShape(BlockState s, BlockGetter l, BlockPos pos) {
		return s.getValue(AXIS) == Direction.Axis.Y ? super.getBlockSupportShape(s, l, pos) : Shapes.or(super.getBlockSupportShape(s, l, pos), Block.box(6, 0, 6, 10, 10, 10));
	}

	@Override
	public FluidState getFluidState(BlockState s) {
		return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
	}

	@Override
	public BlockState rotate(BlockState s, Rotation r) {
		Direction.Axis a = s.getValue(AXIS);
		BlockState out = r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? s.setValue(AXIS, a == Direction.Axis.X ? Direction.Axis.Z : a == Direction.Axis.Z ? Direction.Axis.X : a) : s;
		for (Direction d : Direction.Plane.HORIZONTAL) out = out.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(r.rotate(d)), s.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d)));
		return out;
	}
}
