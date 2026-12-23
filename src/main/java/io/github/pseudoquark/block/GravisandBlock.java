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

/** While any member of a connected group is powered the whole group drops, or floats up when it cannot drop. */
public class GravisandBlock extends Block {
	private static final int MAX_GROUP = 256;

	public GravisandBlock(BlockBehaviour.Properties p) {
		super(p);
	}

	@Override
	public void onPlace(BlockState s, Level l, BlockPos pos, BlockState old, boolean moved) {
		if (!l.isClientSide()) l.getBlockTicks().scheduleTick(pos, this, 2);
	}

	@Override
	public void neighborChanged(BlockState s, Level l, BlockPos pos, Block b, BlockPos from, boolean moved) {
		if (l.hasNeighborSignal(pos)) l.getBlockTicks().scheduleTick(pos, this, 2);
	}

	@Override
	public void tick(BlockState s, ServerLevel l, BlockPos pos, Random r) {
		Set<BlockPos> group = new LinkedHashSet<>(Java8.list(pos));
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
			if (p.getY() > 0 && FallingBlock.isFree(l.getBlockState(p.below()))) fall(l, p);
			else stuck.add(p);
		}
		Collections.reverse(stuck);
		for (BlockPos p : stuck) if (p.getY() < l.getMaxBuildHeight() - 1 && FallingBlock.isFree(l.getBlockState(p.above()))) RisingBlockEntity.rise(l, p, l.getBlockState(p));
	}

	/** This version's falling block only leaves its place a tick later; the rest of the group must not wait for it. */
	private static void fall(ServerLevel l, BlockPos p) {
		FallingBlockEntity e = new FallingBlockEntity(l, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, l.getBlockState(p));
		e.time = 1;
		l.removeBlock(p, false);
		l.addFreshEntity(e);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState s) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState s, Level l, BlockPos pos) {
		return 15;
	}
}
