package io.github.pseudoquark.block;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.nbt.CompoundTag;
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

public class TroughBlock extends Block implements EntityBlock {
	public static final BooleanProperty FULL = BooleanProperty.create("full");
	private static final VoxelShape SHAPE = Shapes.join(Block.box(0, 0, 0, 16, 8, 16), Block.box(2, 2, 2, 14, 8, 14), BooleanOp.ONLY_FIRST);
	private static final VoxelShape ANIMAL_SHAPE = Block.box(0, 0, 0, 16, 24, 16);

	public TroughBlock(BlockBehaviour.Properties p) {
		super(p);
		registerDefaultState(defaultBlockState().setValue(FULL, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(FULL);
	}

	@Override
	public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return SHAPE;
	}

	@Override
	public VoxelShape getInteractionShape(BlockState s, BlockGetter l, BlockPos pos) {
		return Block.box(0, 0, 0, 16, 8, 16);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return c instanceof EntityCollisionContext e && e.getEntity() instanceof Animal ? ANIMAL_SHAPE : SHAPE;
	}

	@Override
	public boolean isPathfindable(BlockState s, BlockGetter l, BlockPos pos, PathComputationType t) {
		return false;
	}

	@Override
	public InteractionResult use(BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!l.isClientSide() && l.getBlockEntity(pos) instanceof Entity be) player.openMenu(be);
		return InteractionResult.sidedSuccess(l.isClientSide());
	}

	@Override
	public void onRemove(BlockState s, Level l, BlockPos pos, BlockState now, boolean moved) {
		if (!s.is(now.getBlock()) && l.getBlockEntity(pos) instanceof Container c) {
			Containers.dropContents(l, pos, c);
			l.updateNeighbourForOutputSignal(pos, this);
		}
		super.onRemove(s, l, pos, now, moved);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState s) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState s, Level l, BlockPos pos) {
		return net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromBlockEntity(l.getBlockEntity(pos));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
		return new Entity(pos, s);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
		return l.isClientSide() ? null : (level, pos, state, be) -> ((Entity) be).feed((ServerLevel) level);
	}

	public static class Entity extends RandomizableContainerBlockEntity {
		private NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);

		public Entity(BlockPos pos, BlockState s) {
			super(PqBlockEntities.TROUGH, pos, s);
		}

		void feed(ServerLevel l) {
			boolean full = !isEmpty();
			if (getBlockState().getValue(FULL) != full) l.setBlock(worldPosition, getBlockState().setValue(FULL, full), 3);
			if (!full || !Features.on("feeding_trough") || (l.getGameTime() + worldPosition.asLong()) % 20 != 0) return;
			int range = Features.opt("feeding_trough", "range");
			List<Animal> near = l.getEntitiesOfClass(Animal.class, new AABB(worldPosition).inflate(range, 3, range), a -> a.isAlive() && !a.isBaby());
			boolean crowded = near.size() > Features.opt("feeding_trough", "max_animals");
			Vec3 c = Vec3.atBottomCenterOf(worldPosition);
			for (Animal a : near) {
				if (a.getAge() != 0 || a.isInLove() || l.getGameTime() < PqAttachments.TROUGH_COOLDOWN.get(a, 0L)) continue;
				int slot = -1;
				for (int i = 0; i < items.size() && slot < 0; i++) if (!items.get(i).isEmpty() && a.isFood(items.get(i))) slot = i;
				if (slot < 0) continue;
				double reach = 1.6 + a.getBbWidth() / 2;
				if (a.distanceToSqr(c) > reach * reach) {
					if (!a.isPassenger()) a.getNavigation().moveTo(c.x, c.y, c.z, 1.1);
					continue;
				}
				a.getLookControl().setLookAt(c);
				l.playSound(null, worldPosition, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.6F, 1.0F);
				removeItem(slot, 1);
				PqAttachments.TROUGH_COOLDOWN.set(a, l.getGameTime() + Features.opt("feeding_trough", "cooldown"));
				if (!crowded) {
					PqAttachments.TROUGH_FED.set(a, true);
					a.setInLove(null);
				}
				if (isEmpty()) return;
			}
		}

		@Override
		public int getContainerSize() {
			return 9;
		}

		@Override
		protected NonNullList<ItemStack> getItems() {
			return items;
		}

		@Override
		protected void setItems(NonNullList<ItemStack> list) {
			items = list;
		}

		@Override
		protected net.minecraft.network.chat.Component getDefaultName() {
			return new net.minecraft.network.chat.TranslatableComponent("container.pseudoquark.feeding_trough");
		}

		@Override
		protected net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, Inventory inv) {
			return new net.minecraft.world.inventory.DispenserMenu(id, inv, this);
		}

		@Override
		protected void saveAdditional(CompoundTag out) {
			super.saveAdditional(out);
			if (!trySaveLootTable(out)) ContainerHelper.saveAllItems(out, items);
		}

		@Override
		public void load(CompoundTag in) {
			super.load(in);
			items = NonNullList.withSize(9, ItemStack.EMPTY);
			if (!tryLoadLootTable(in)) ContainerHelper.loadAllItems(in, items);
		}
	}
}
