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

/** FACING is the input side. One side output is drawn on each rising edge and held until the input drops. */
public class RandomizerBlock extends Block {
	public enum Output implements StringRepresentable {
		NONE, LEFT, RIGHT;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<Output> OUTPUT = EnumProperty.create("output", Output.class);

	public RandomizerBlock(BlockBehaviour.Properties p) {
		super(p);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OUTPUT, Output.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(FACING, OUTPUT);
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return Block.box(0, 0, 0, 16, 2, 16);
	}

	@Override
	protected boolean canSurvive(BlockState s, LevelReader l, BlockPos pos) {
		return l.getBlockState(pos.below()).isFaceSturdy(l, pos.below(), Direction.UP, SupportType.RIGID);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext c) {
		return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
	}

	@Override
	protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos pos, Direction d, BlockPos np, BlockState ns, RandomSource r) {
		return d == Direction.DOWN && !canSurvive(s, l, pos) ? Blocks.AIR.defaultBlockState() : s;
	}

	private static boolean input(Level l, BlockPos pos, BlockState s) {
		Direction in = s.getValue(FACING);
		BlockPos p = pos.relative(in);
		BlockState n = l.getBlockState(p);
		return l.getSignal(p, in) > 0 || n.is(Blocks.REDSTONE_WIRE) && n.getValue(RedStoneWireBlock.POWER) > 0;
	}

	@Override
	protected void neighborChanged(BlockState s, Level l, BlockPos pos, Block b, @Nullable Orientation o, boolean moved) {
		if (!l.isClientSide() && input(l, pos, s) != (s.getValue(OUTPUT) != Output.NONE) && !l.getBlockTicks().willTickThisTick(pos, this)) l.scheduleTick(pos, this, 2);
	}

	@Override
	protected void onPlace(BlockState s, Level l, BlockPos pos, BlockState old, boolean moved) {
		if (!old.is(this) && !l.isClientSide() && input(l, pos, s)) l.scheduleTick(pos, this, 1);
	}

	@Override
	protected void tick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
		boolean in = input(l, pos, s);
		if (in == (s.getValue(OUTPUT) != Output.NONE)) return;
		l.setBlock(pos, s.setValue(OUTPUT, !in ? Output.NONE : r.nextBoolean() ? Output.LEFT : Output.RIGHT), 3);
		notifySides(s, l, pos);
	}

	private void notifySides(BlockState s, Level l, BlockPos pos) {
		for (Direction d : new Direction[] {s.getValue(FACING).getClockWise(), s.getValue(FACING).getCounterClockWise()}) l.updateNeighborsAt(pos.relative(d), this);
	}

	@Override
	protected void onRemove(BlockState s, Level l, BlockPos pos, BlockState now, boolean moved) {
		if (!moved && !s.is(now.getBlock())) notifySides(s, l, pos);
		super.onRemove(s, l, pos, now, moved);
	}

	@Override
	protected boolean isSignalSource(BlockState s) {
		return true;
	}

	@Override
	protected int getSignal(BlockState s, BlockGetter l, BlockPos pos, Direction asked) {
		Direction out = asked.getOpposite();
		return switch (s.getValue(OUTPUT)) {
			case NONE -> 0;
			case LEFT -> out == s.getValue(FACING).getClockWise() ? 15 : 0;
			case RIGHT -> out == s.getValue(FACING).getCounterClockWise() ? 15 : 0;
		};
	}

	@Override
	protected int getDirectSignal(BlockState s, BlockGetter l, BlockPos pos, Direction asked) {
		return getSignal(s, l, pos, asked);
	}

	/** NeoForge and Forge ask the block under these two names, Fabric goes through RedStoneWireBlockMixin. */
	public boolean canRedstoneConnectTo(BlockState s, BlockGetter l, BlockPos pos, @Nullable Direction d) {
		return wires(s, d);
	}

	public boolean canConnectRedstone(BlockState s, BlockGetter l, BlockPos pos, @Nullable Direction d) {
		return wires(s, d);
	}

	public static boolean wires(BlockState s, @Nullable Direction d) {
		return d != null && d != s.getValue(FACING);
	}

	@Override
	protected BlockState rotate(BlockState s, Rotation r) {
		return s.setValue(FACING, r.rotate(s.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState s, Mirror m) {
		return s.rotate(m.getRotation(s.getValue(FACING)));
	}
}
