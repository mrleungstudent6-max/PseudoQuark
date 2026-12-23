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

		@Override
		public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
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
		private static final Map<Direction.Axis, VoxelShape> SHAPES = Map.of(
			Direction.Axis.Y, Shapes.join(Shapes.block(), Block.box(2, 0, 2, 14, 16, 14), BooleanOp.ONLY_FIRST),
			Direction.Axis.X, Shapes.join(Shapes.block(), Block.box(0, 2, 2, 16, 14, 14), BooleanOp.ONLY_FIRST),
			Direction.Axis.Z, Shapes.join(Shapes.block(), Block.box(2, 2, 0, 14, 14, 16), BooleanOp.ONLY_FIRST));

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
			return super.getStateForPlacement(c).setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).isSourceOfType(Fluids.WATER));
		}

		@Override
		public FluidState getFluidState(BlockState s) {
			return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
		}

		@Override
		public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos pos, BlockPos np) {
			if (s.getValue(WATERLOGGED)) l.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
			return super.updateShape(s, d, ns, l, pos, np);
		}
	}

	public static class Hedge extends FenceBlock {
		public static final TagKey<Block> HEDGES = TagKey.create(net.minecraft.core.Registry.BLOCK_REGISTRY, PseudoQuark.id("hedges"));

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
			return c instanceof EntityCollisionContext e && (e.getEntity() instanceof ItemEntity || e.getEntity() instanceof ExperienceOrb) ? Shapes.empty() : SHAPE;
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

	public static class HorizontalCarpet extends CarpetBlock {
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

	/** Grows on deepslate and other deep stone, whatever the light level. */
	public static class GlowMushroom extends BushBlock implements BonemealableBlock {
			public GlowMushroom(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos pos) {
			return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(Content.block("glow_mushroom_block"));
		}

		@Override
		public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
			return Block.box(4, 0, 4, 12, 13, 12);
		}

		@Override
		public void randomTick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
			if (r.nextInt(25) != 0) return;
			int near = 0;
			for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) if (l.getBlockState(p).is(this) && ++near >= 5) return;
			spread(s, l, pos, r);
		}

		private void spread(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
			BlockPos p = pos.offset(r.nextInt(5) - 2, r.nextInt(3) - 1, r.nextInt(5) - 2);
			if (l.isEmptyBlock(p) && s.canSurvive(l, p)) l.setBlock(p, s, 2);
		}

		@Override
		public boolean isValidBonemealTarget(BlockGetter l, BlockPos pos, BlockState s, boolean client) {
			return true;
		}

		@Override
		public boolean isBonemealSuccess(Level l, RandomSource r, BlockPos pos, BlockState s) {
			return true;
		}

		@Override
		public void performBonemeal(ServerLevel l, RandomSource r, BlockPos pos, BlockState s) {
			if (r.nextInt(4) == 0) growGiant(l, pos, r);
			else for (int i = 0; i < 4; i++) spread(s, l, pos, r);
		}

		public static boolean growGiant(LevelAccessor l, BlockPos pos, RandomSource r) {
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
			l.scheduleTick(pos, this, 200);
		}

		@Override
		public void tick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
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
			if (player.getAbilities().instabuild) return;
			Inventory inv = player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) {
				if (inv.getItem(i).is(Items.GLASS_BOTTLE)) {
					inv.getItem(i).shrink(1);
					inv.placeItemBackInInventory(new ItemStack(Content.item("bottled_cloud")));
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
		public void randomTick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {}

		@Override
		public ItemStack getCloneItemStack(BlockGetter l, BlockPos pos, BlockState s) {
			return new ItemStack(Items.VINE);
		}
	}
}
