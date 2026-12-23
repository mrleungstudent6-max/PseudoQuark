package io.github.pseudoquark.block;

import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import io.github.pseudoquark.item.ItemData;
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

/** Small blocks that need only a few lines of behaviour each. */
public final class SimpleBlocks {
	public static final Material CLOUD = new Material.Builder(MaterialColor.NONE).noCollider().nonSolid().replaceable().build();

	private SimpleBlocks() {}

	/** Pistons treat it in their own way. */
	public static class Pushed extends Block {
		private final PushReaction reaction;

		public Pushed(PushReaction reaction, BlockBehaviour.Properties p) {
			super(p);
			this.reaction = reaction;
		}

		@Override
		public PushReaction getPistonPushReaction(BlockState s) {
			return reaction;
		}
	}

	/** Stays pressed for a time of its own; ButtonBlockMixin asks for it. */
	public static class TimedButton extends ButtonBlock {
		public final int ticks;
		private final boolean wooden;

		public TimedButton(boolean wooden, int ticks, BlockBehaviour.Properties p) {
			super(wooden, p);
			this.wooden = wooden;
			this.ticks = ticks;
		}

		@Override
		protected SoundEvent getSound(boolean on) {
			return wooden ? on ? SoundEvents.WOODEN_BUTTON_CLICK_ON : SoundEvents.WOODEN_BUTTON_CLICK_OFF : on ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF;
		}
	}

	public static class PlayerPlate extends PressurePlateBlock {
		public PlayerPlate(BlockBehaviour.Properties p) {
			super(Sensitivity.EVERYTHING, p);
		}

		@Override
		protected int getSignalStrength(Level level, BlockPos pos) {
			return !level.getEntitiesOfClass(Player.class, TOUCH_AABB.move(pos), EntitySelector.NO_SPECTATORS.and(e -> !e.isIgnoringBlockTriggers())).isEmpty() ? 15 : 0;
		}
	}

	/** Ladder that may also hang from another ladder of any kind directly above it. */
	public static class FreeLadder extends LadderBlock {
		public FreeLadder(BlockBehaviour.Properties p) {
			super(p);
		}
	}

	public static class StoneFurnace extends FurnaceBlock {
		public StoneFurnace(BlockBehaviour.Properties p) {
			super(p);
		}

		@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
		@Override
		public void animateTick(BlockState s, Level level, BlockPos pos, Random r) {
			super.animateTick(s, level, pos, r);
			if (s.getValue(LIT) && this == Content.block("blackstone_furnace") && level.getBlockState(pos.below()).is(BlockTags.SOUL_FIRE_BASE_BLOCKS)) {
				Direction d = s.getValue(FACING);
				double side = r.nextDouble() * 0.6 - 0.3;
				level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5 + d.getStepX() * 0.52 + d.getStepZ() * side, pos.getY() + r.nextDouble() * 6 / 16, pos.getZ() + 0.5 + d.getStepZ() * 0.52 + d.getStepX() * side, 0, 0, 0);
			}
		}
	}

	public static class HollowLog extends RotatedPillarBlock implements SimpleWaterloggedBlock {
		public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
		private static final Map<Direction.Axis, VoxelShape> SHAPES = Java8.map(
			Java8.entry(Direction.Axis.Y, Shapes.join(Shapes.block(), Block.box(2, 0, 2, 14, 16, 14), BooleanOp.ONLY_FIRST)),
			Java8.entry(Direction.Axis.X, Shapes.join(Shapes.block(), Block.box(0, 2, 2, 16, 14, 14), BooleanOp.ONLY_FIRST)),
			Java8.entry(Direction.Axis.Z, Shapes.join(Shapes.block(), Block.box(2, 2, 0, 14, 14, 16), BooleanOp.ONLY_FIRST)));

		public HollowLog(BlockBehaviour.Properties p) {
			super(p);
			registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
			super.createBlockStateDefinition(b);
			b.add(WATERLOGGED);
		}

		@Override
		public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return SHAPES.get(s.getValue(AXIS));
		}

		@Override
		public VoxelShape getInteractionShape(BlockState s, BlockGetter l, BlockPos pos) {
			return Shapes.empty();
		}

		@Override
		public boolean useShapeForLightOcclusion(BlockState s) {
			return true;
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			return super.getStateForPlacement(c).setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER);
		}

		@Override
		public FluidState getFluidState(BlockState s) {
			return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
		}

		@Override
		public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos pos, BlockPos np) {
			if (s.getValue(WATERLOGGED)) l.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
			return super.updateShape(s, d, ns, l, pos, np);
		}
	}

	public static class Hedge extends FenceBlock {
		public static final Tag<Block> HEDGES = net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("hedges"));

		public Hedge(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public boolean connectsTo(BlockState s, boolean solid, Direction d) {
			return s.is(HEDGES) || super.connectsTo(s, solid, d);
		}
	}

	/** Items drop through; animals treat it as a gap unless leashed. */
	public static class Grate extends Block {
		private static final VoxelShape SHAPE = Block.box(0, 15, 0, 16, 16, 16);

		public Grate(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return SHAPE;
		}

		@Override
		public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return LookingEntity.of(c) instanceof ItemEntity || LookingEntity.of(c) instanceof ExperienceOrb ? Shapes.empty() : SHAPE;
		}

		@Override
		public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos pos) {
			return true;
		}

		@Override
		public boolean isPathfindable(BlockState s, BlockGetter l, BlockPos pos, PathComputationType t) {
			return false;
		}
	}

	private static BlockState axisForPlacement(Block b, BlockPlaceContext c) {
		return b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, c.getHorizontalDirection().getAxis());
	}

	private static BlockState rotateAxis(BlockState s, Rotation r) {
		return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? s.cycle(BlockStateProperties.HORIZONTAL_AXIS) : s;
	}

	public static class HorizontalPillar extends Block {
		public HorizontalPillar(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
			b.add(BlockStateProperties.HORIZONTAL_AXIS);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			return axisForPlacement(this, c);
		}

		@Override
		public BlockState rotate(BlockState s, Rotation r) {
			return rotateAxis(s, r);
		}
	}

	// vanilla keeps these constructors to itself

	public static class Stairs extends StairBlock {
		public Stairs(BlockState base, BlockBehaviour.Properties p) {
			super(base, p);
		}
	}

	public static class Plate extends PressurePlateBlock {
		public Plate(BlockBehaviour.Properties p) {
			super(Sensitivity.EVERYTHING, p);
		}
	}

	public static class Sapling extends SaplingBlock {
		public Sapling(net.minecraft.world.level.block.grower.AbstractTreeGrower tree, BlockBehaviour.Properties p) {
			super(tree, p);
		}
	}

	public static class Chest extends ChestBlock {
		public Chest(BlockBehaviour.Properties p) {
			super(p, () -> BlockEntityType.CHEST);
		}
	}

	public static class Pane extends IronBarsBlock {
		public Pane(BlockBehaviour.Properties p) {
			super(p);
		}
	}

	public static class Door extends DoorBlock {
		public Door(BlockBehaviour.Properties p) {
			super(p);
		}
	}

	public static class Trapdoor extends TrapDoorBlock {
		public Trapdoor(BlockBehaviour.Properties p) {
			super(p);
		}
	}

	/** Vanilla's carpet comes with a colour of wool in this version. */
	public static class FlatCarpet extends Block {
		private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

		public FlatCarpet(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return SHAPE;
		}

		@Override
		public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos pos, BlockPos np) {
			return s.canSurvive(l, pos) ? super.updateShape(s, d, ns, l, pos, np) : Blocks.AIR.defaultBlockState();
		}

		@Override
		public boolean canSurvive(BlockState s, LevelReader l, BlockPos pos) {
			return !l.isEmptyBlock(pos.below());
		}
	}

	/** A crystal on any side of a block. */
	public static class Cluster extends Block implements SimpleWaterloggedBlock {
		public static final DirectionProperty FACING = BlockStateProperties.FACING;
		public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
		private static final Map<Direction, VoxelShape> SHAPES = Java8.map(
			Java8.entry(Direction.UP, Block.box(3, 0, 3, 13, 7, 13)), Java8.entry(Direction.DOWN, Block.box(3, 9, 3, 13, 16, 13)),
			Java8.entry(Direction.NORTH, Block.box(3, 3, 9, 13, 13, 16)), Java8.entry(Direction.SOUTH, Block.box(3, 3, 0, 13, 13, 7)),
			Java8.entry(Direction.EAST, Block.box(0, 3, 3, 7, 13, 13)), Java8.entry(Direction.WEST, Block.box(9, 3, 3, 16, 13, 13)));

		public Cluster(BlockBehaviour.Properties p) {
			super(p);
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(WATERLOGGED, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
			b.add(FACING, WATERLOGGED);
		}

		@Override
		public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return SHAPES.get(s.getValue(FACING));
		}

		@Override
		public boolean canSurvive(BlockState s, LevelReader l, BlockPos pos) {
			BlockPos on = pos.relative(s.getValue(FACING).getOpposite());
			return l.getBlockState(on).isFaceSturdy(l, on, s.getValue(FACING));
		}

		@Override
		public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos pos, BlockPos np) {
			if (s.getValue(WATERLOGGED)) l.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
			return d == s.getValue(FACING).getOpposite() && !s.canSurvive(l, pos) ? Blocks.AIR.defaultBlockState() : s;
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			return defaultBlockState().setValue(FACING, c.getClickedFace()).setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER);
		}

		@Override
		public BlockState rotate(BlockState s, Rotation r) {
			return s.setValue(FACING, r.rotate(s.getValue(FACING)));
		}

		@Override
		public BlockState mirror(BlockState s, Mirror m) {
			return s.setValue(FACING, m.mirror(s.getValue(FACING)));
		}

		@Override
		public FluidState getFluidState(BlockState s) {
			return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
		}

		@Override
		public PushReaction getPistonPushReaction(BlockState s) {
			return PushReaction.DESTROY;
		}
	}

	public static class HorizontalCarpet extends FlatCarpet {
		public HorizontalCarpet(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
			b.add(BlockStateProperties.HORIZONTAL_AXIS);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			return axisForPlacement(this, c);
		}

		@Override
		public BlockState rotate(BlockState s, Rotation r) {
			return rotateAxis(s, r);
		}
	}

	/** Grows on stone and soil, whatever the light level. */
	public static class GlowMushroom extends BushBlock implements BonemealableBlock {
		public GlowMushroom(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos pos) {
			return s.is(BlockTags.BASE_STONE_OVERWORLD) || super.mayPlaceOn(s, l, pos) || s.is(Content.block("glow_mushroom_block"));
		}

		@Override
		public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return Block.box(4, 0, 4, 12, 13, 12);
		}

		@Override
		public void randomTick(BlockState s, ServerLevel l, BlockPos pos, Random r) {
			if (r.nextInt(25) != 0) return;
			int near = 0;
			for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) if (l.getBlockState(p).is(this) && ++near >= 5) return;
			spread(s, l, pos, r);
		}

		private void spread(BlockState s, ServerLevel l, BlockPos pos, Random r) {
			BlockPos p = pos.offset(r.nextInt(5) - 2, r.nextInt(3) - 1, r.nextInt(5) - 2);
			if (l.isEmptyBlock(p) && s.canSurvive(l, p)) l.setBlock(p, s, 2);
		}

		@Override
		public boolean isValidBonemealTarget(BlockGetter l, BlockPos pos, BlockState s, boolean client) {
			return true;
		}

		@Override
		public boolean isBonemealSuccess(Level l, Random r, BlockPos pos, BlockState s) {
			return true;
		}

		@Override
		public void performBonemeal(ServerLevel l, Random r, BlockPos pos, BlockState s) {
			if (r.nextInt(4) == 0) growGiant(l, pos, r);
			else for (int i = 0; i < 4; i++) spread(s, l, pos, r);
		}

		public static boolean growGiant(LevelAccessor l, BlockPos pos, Random r) {
			int h = 4 + r.nextInt(3);
			for (int y = 1; y <= h; y++) if (!l.getBlockState(pos.above(y)).getMaterial().isReplaceable()) return false;
			BlockState stem = Content.block("glow_mushroom_stem").defaultBlockState(), cap = Content.block("glow_mushroom_block").defaultBlockState();
			for (int y = 0; y < h; y++) l.setBlock(pos.above(y), stem, 3);
			for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -1; y <= 0; y++) {
				boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 2, corner = Math.abs(x) == 2 && Math.abs(z) == 2;
				if (corner || (y == 0) == rim) continue;
				BlockPos p = pos.offset(x, h + y, z);
				if (l.getBlockState(p).getMaterial().isReplaceable()) l.setBlock(p, cap, 3);
			}
			return true;
		}
	}

	/** Temporary foothold: vanishes on its own, or is swapped for the block the player holds. */
	public static class Cloud extends Block {
		public Cloud(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public void onPlace(BlockState s, Level l, BlockPos pos, BlockState old, boolean moved) {
			l.getBlockTicks().scheduleTick(pos, this, 200);
		}

		@Override
		public void tick(BlockState s, ServerLevel l, BlockPos pos, Random r) {
			l.removeBlock(pos, false);
		}

		@Override
		public InteractionResult use(BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof BlockItem item) {
				InteractionResult result = item.place(new BlockPlaceContext(l, player, hand, stack, hit));
				if (result.consumesAction() && !l.isClientSide()) giveBack(player);
				return result.consumesAction() ? InteractionResult.sidedSuccess(l.isClientSide()) : result;
			}
			if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
			if (!l.isClientSide()) {
				l.removeBlock(pos, false);
				giveBack(player);
			}
			return InteractionResult.sidedSuccess(l.isClientSide());
		}

		/** Refills an empty bottle if the player has one. */
		private static void giveBack(Player player) {
			if (player.abilities.instabuild) return;
			Inventory inv = player.inventory;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				if (inv.getItem(i).getItem() == Items.GLASS_BOTTLE) {
					inv.getItem(i).shrink(1);
					inv.placeItemBackInInventory(player.level, new ItemStack(Content.item("bottled_cloud")));
					return;
				}
			}
		}
	}

	/** Colours a beacon beam while lit; an unlit lamp lets the beam through unchanged. */
	public static class CrystalLamp extends RedstoneLampBlock implements BeaconBeamBlock {
		public final int rgb;

		public CrystalLamp(int rgb, BlockBehaviour.Properties p) {
			super(p);
			this.rgb = 0xFF000000 | rgb;
		}

		/** Vanilla only knows dyes here; {@link #beam} has the real colour. */
		@Override
		public DyeColor getColor() {
			return DyeColor.WHITE;
		}

		public static int beam(BeaconBeamBlock b) {
			return b instanceof CrystalLamp c ? c.rgb : 0xFF000000 | ItemData.rgb(b.getColor());
		}
	}

	/** Vine that was sheared: keeps its shape but never spreads. */
	public static class CutVine extends VineBlock {
		public CutVine(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public void randomTick(BlockState s, ServerLevel l, BlockPos pos, Random r) {}

		@Override
		public ItemStack getCloneItemStack(BlockGetter l, BlockPos pos, BlockState s) {
			return new ItemStack(Items.VINE);
		}
	}
}
