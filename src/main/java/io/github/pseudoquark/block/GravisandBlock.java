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

/** While any member of a connected group is powered the whole group drops, or floats up when it cannot drop. */
public class GravisandBlock extends Block implements Fallable {
	private static final int MAX_GROUP = 256;

	public GravisandBlock(BlockBehaviour.Properties p) {
		super(p);
	}

	@Override
	protected void onPlace(BlockState s, Level l, BlockPos pos, BlockState old, boolean moved) {
		if (!l.isClientSide()) l.scheduleTick(pos, this, 2);
	}

	@Override
	protected void neighborChanged(BlockState s, Level l, BlockPos pos, Block b, @Nullable Orientation o, boolean moved) {
		if (l.hasNeighborSignal(pos)) l.scheduleTick(pos, this, 2);
	}

	@Override
	protected void tick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
		Set<BlockPos> group = new LinkedHashSet<>(List.of(pos));
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(group);
		boolean powered = false;
		while (!queue.isEmpty() && group.size() < MAX_GROUP) {
			BlockPos p = queue.poll();
			powered |= l.hasNeighborSignal(p);
			for (Direction d : Direction.values()) {
				BlockPos n = p.relative(d);
				if (l.isLoaded(n) && l.getBlockState(n).is(this) && group.add(n)) queue.add(n);
			}
		}
		for (BlockPos p : group) powered |= l.hasNeighborSignal(p);
		if (!powered) return;
		List<BlockPos> order = new ArrayList<>(group);
		order.sort(Comparator.comparingInt(BlockPos::getY));
		List<BlockPos> stuck = new ArrayList<>();
		for (BlockPos p : order) {
			if (p.getY() > l.getMinY() && FallingBlock.isFree(l.getBlockState(p.below()))) FallingBlockEntity.fall(l, p, l.getBlockState(p));
			else stuck.add(p);
		}
		for (BlockPos p : stuck.reversed()) if (p.getY() < l.getMaxY() && FallingBlock.isFree(l.getBlockState(p.above()))) RisingBlockEntity.rise(l, p, l.getBlockState(p));
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState s) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos pos, Direction d) {
		return 15;
	}
}
