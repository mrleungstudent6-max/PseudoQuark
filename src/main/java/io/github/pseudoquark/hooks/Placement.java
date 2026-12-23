package io.github.pseudoquark.hooks;

import io.github.pseudoquark.Features;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Locked placement direction, kept per player on both sides. */
public final class Placement {
	/** half: 0 none, 1 bottom, 2 top. */
	public record Lock(Direction dir, int half) {}

	private static final Map<Player, Lock> LOCKS = Collections.synchronizedMap(new WeakHashMap<>());

	private Placement() {}

	public static Lock get(Player p) {
		return p == null || !Features.on("lock_rotation") ? null : LOCKS.get(p);
	}

	/** dir 0 unlocks, otherwise it is the direction's number plus one. */
	public static void set(Player p, int dir, int half) {
		if (dir < 1 || dir > 6 || half < 0 || half > 2) LOCKS.remove(p);
		else LOCKS.put(p, new Lock(Direction.from3DDataValue(dir - 1), half));
	}

	public static void clear(Player p) {
		LOCKS.remove(p);
	}

	/** Reads the lock out of an existing block, or from the clicked face when it has no direction of its own. */
	public static Lock of(BlockState s, Direction face, double hitY) {
		int half = 0;
		if (s.hasProperty(BlockStateProperties.HALF)) half = s.getValue(BlockStateProperties.HALF) == Half.TOP ? 2 : 1;
		else if (s.hasProperty(SlabBlock.TYPE)) half = s.getValue(SlabBlock.TYPE) == SlabType.TOP ? 2 : 1;
		for (Property<?> p : s.getProperties()) {
			if (p.getValueClass() == Direction.class) return new Lock((Direction) s.getValue(p), half);
			if (p.getValueClass() == Direction.Axis.class) return new Lock(Direction.get(Direction.AxisDirection.POSITIVE, (Direction.Axis) s.getValue(p)), half);
		}
		return new Lock(face, half != 0 ? half : hitY > 0.5 ? 2 : 1);
	}

	public static BlockState apply(BlockState s, Lock lock) {
		BlockState out = s;
		// beds, doors and wall-mounted blocks depend on their surroundings and keep vanilla's choice
		if (s.getBlock() instanceof BedBlock || s.getBlock() instanceof DoorBlock || s.hasProperty(BlockStateProperties.ATTACH_FACE)) return s;
		for (Property<?> p : s.getProperties()) {
			if (p.getValueClass() == Direction.class) out = with(out, p, lock.dir);
			else if (p.getValueClass() == Direction.Axis.class) out = with(out, p, lock.dir.getAxis());
		}
		if (lock.half != 0 && out.hasProperty(BlockStateProperties.HALF)) out = out.setValue(BlockStateProperties.HALF, lock.half == 2 ? Half.TOP : Half.BOTTOM);
		if (lock.half != 0 && out.hasProperty(SlabBlock.TYPE) && out.getValue(SlabBlock.TYPE) != SlabType.DOUBLE) out = out.setValue(SlabBlock.TYPE, lock.half == 2 ? SlabType.TOP : SlabType.BOTTOM);
		return out;
	}

	@SuppressWarnings("unchecked")
	private static <T extends Comparable<T>> BlockState with(BlockState s, Property<T> p, Object value) {
		return p.getPossibleValues().contains(value) ? s.setValue(p, (T) value) : s;
	}
}
