package io.github.pseudoquark.block;

import io.github.pseudoquark.*;
import io.github.pseudoquark.item.ItemData;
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

/** Hangs from a block or more rope. Extending and retracting carries the block at its lower end. */
public class RopeBlock extends Block implements SimpleWaterloggedBlock {
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	public RopeBlock(BlockBehaviour.Properties p) {
		super(p);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	public PushReaction getPistonPushReaction(BlockState s) {
		return PushReaction.DESTROY;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(WATERLOGGED);
	}

	@Override
	public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return Block.box(6, 0, 6, 10, 16, 10);
	}

	@Override
	public boolean canSurvive(BlockState s, LevelReader l, BlockPos pos) {
		BlockState up = l.getBlockState(pos.above());
		return up.is(this) || up.isFaceSturdy(l, pos.above(), Direction.DOWN, SupportType.CENTER);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext c) {
		return defaultBlockState().setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).isSourceOfType(Fluids.WATER));
	}

	@Override
	public FluidState getFluidState(BlockState s) {
		return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
	}

	@Override
	public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos pos, BlockPos np) {
		if (s.getValue(WATERLOGGED)) l.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
		return d == Direction.UP && !canSurvive(s, l, pos) ? Blocks.AIR.defaultBlockState() : s;
	}

	private BlockPos end(LevelReader l, BlockPos pos) {
		BlockPos p = pos;
		while (l.getBlockState(p.below()).is(this)) p = p.below();
		return p;
	}

	private int length(LevelReader l, BlockPos end) {
		int n = 1;
		while (l.getBlockState(end.above(n)).is(this)) n++;
		return n;
	}

	/** Moves the block at `from` one cell, or reports false when it has to stay. */
	private static boolean moveLoad(Level l, BlockPos from, BlockPos to) {
		BlockState load = l.getBlockState(from);
		if (load.isAir() || load.hasBlockEntity() || load.getDestroySpeed(l, from) < 0 || load.getPistonPushReaction() != PushReaction.NORMAL) return false;
		FluidState into = l.getFluidState(to);
		l.setBlock(from, l.getFluidState(from).createLegacyBlock(), 3);
		BlockState placed = Block.updateFromNeighbourShapes(load, l, to);
		if (placed.hasProperty(WATERLOGGED)) placed = placed.setValue(WATERLOGGED, into.isSourceOfType(Fluids.WATER));
		l.setBlock(to, placed, 3);
		return true;
	}

	public boolean extend(Level l, BlockPos pos) {
		BlockPos end = end(l, pos), next = end.below();
		if (next.getY() < l.getMinBuildHeight() || length(l, end) >= Features.opt("rope", "max_length")) return false;
		if (!l.getBlockState(next).getMaterial().isReplaceable()) {
			if (!l.getBlockState(next.below()).getMaterial().isReplaceable() || next.below().getY() < l.getMinBuildHeight() || !moveLoad(l, next, next.below())) return false;
		}
		l.setBlock(next, defaultBlockState().setValue(WATERLOGGED, l.getFluidState(next).isSourceOfType(Fluids.WATER)), 3);
		l.playSound(null, next, SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 0.5F, 1.0F);
		return true;
	}

	public boolean retract(Level l, BlockPos pos) {
		BlockPos end = end(l, pos);
		l.setBlock(end, l.getFluidState(end).createLegacyBlock(), 3);
		moveLoad(l, end.below(), end);
		l.playSound(null, end, SoundEvents.LEASH_KNOT_BREAK, SoundSource.BLOCKS, 0.5F, 1.0F);
		return true;
	}

	@Override
	public InteractionResult use(BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(asItem()) && !player.isSecondaryUseActive()) {
			if (l.isClientSide()) return InteractionResult.SUCCESS;
			if (!extend(l, pos)) return InteractionResult.FAIL;
			ItemData.consume(stack, 1, player);
			return InteractionResult.CONSUME;
		}
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!player.mayBuild()) return InteractionResult.PASS;
		if (!l.isClientSide() && retract(l, pos) && !player.getAbilities().instabuild) player.getInventory().placeItemBackInInventory(new ItemStack(this));
		return InteractionResult.sidedSuccess(l.isClientSide());
	}
}
