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
import org.jspecify.annotations.Nullable;

/** One-slot pass-through; the block entity drops whatever it holds on the same or the following tick. */
public class ChuteBlock extends Block implements EntityBlock {
	private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 8, 0, 16, 16, 16), Block.box(4, 0, 4, 12, 8, 12));

	public ChuteBlock(BlockBehaviour.Properties p) {
		super(p);
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return SHAPE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
		return new Entity(pos, s);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
		return l.isClientSide() ? null : (level, pos, state, be) -> ((Entity) be).eject();
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos pos, boolean moved) {
		Containers.updateNeighboursAfterDestroy(s, l, pos);
	}

	public static class Entity extends BlockEntity implements WorldlyContainer {
		private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);

		public Entity(BlockPos pos, BlockState s) {
			super(PqBlockEntities.CHUTE, pos, s);
		}

		public boolean canOutput() {
			BlockPos below = worldPosition.below();
			return level != null && !level.hasNeighborSignal(worldPosition) && level.getBlockState(below).getCollisionShape(level, below).isEmpty();
		}

		void eject() {
			ItemStack stack = items.getFirst();
			if (stack.isEmpty() || !canOutput()) return;
			ItemEntity e = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() - 0.3, worldPosition.getZ() + 0.5, stack);
			e.setDeltaMovement(Vec3.ZERO);
			e.setDefaultPickUpDelay();
			if (!level.addFreshEntity(e)) return;
			items.set(0, ItemStack.EMPTY);
			setChanged();
		}

		@Override
		public int[] getSlotsForFace(Direction d) {
			return d == Direction.DOWN ? new int[0] : new int[] {0};
		}

		@Override
		public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction d) {
			return d != Direction.DOWN && canPlaceItem(slot, stack);
		}

		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return canOutput();
		}

		@Override
		public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction d) {
			return false;
		}

		@Override
		public int getContainerSize() {
			return 1;
		}

		@Override
		public boolean isEmpty() {
			return items.getFirst().isEmpty();
		}

		@Override
		public ItemStack getItem(int slot) {
			return items.get(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int n) {
			ItemStack out = ContainerHelper.removeItem(items, slot, n);
			setChanged();
			return out;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return ContainerHelper.takeItem(items, slot);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			items.set(slot, stack);
			setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return false;
		}

		@Override
		public void clearContent() {
			items.clear();
		}

		@Override
		public void preRemoveSideEffects(BlockPos pos, BlockState s) {
			if (level != null) Containers.dropContents(level, pos, this);
		}

		@Override
		protected void loadAdditional(net.minecraft.world.level.storage.ValueInput in) {
			super.loadAdditional(in);
			items.clear();
			ContainerHelper.loadAllItems(in, items);
		}

		@Override
		protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput out) {
			super.saveAdditional(out);
			ContainerHelper.saveAllItems(out, items);
		}
	}
}
