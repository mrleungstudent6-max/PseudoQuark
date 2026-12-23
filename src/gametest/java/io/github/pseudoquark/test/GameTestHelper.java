package io.github.pseudoquark.test;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.*;

/** One running test with a box of 8 x 8 x 8 blocks of its own; works like the class of the same name in later versions of the game. */
final class GameTestHelper {
	private record Later(int tick, Runnable what) {}

	private final ServerLevel level;
	private final BlockPos origin;
	private final int timeout;
	private final List<Later> later = new ArrayList<>();
	private final List<Runnable> always = new ArrayList<>();
	private Runnable until;
	private int tick;
	private boolean done;
	private Throwable error;

	GameTestHelper(ServerLevel level, BlockPos origin, int timeout) {
		this.level = level;
		this.origin = origin;
		this.timeout = timeout;
	}

	// ------------------------------------------------------------ for the runner

	boolean over() {
		return done || error != null;
	}

	Throwable error() {
		return error;
	}

	void guard(Runnable r) {
		try {
			r.run();
		} catch (Throwable t) {
			if (!over()) error = t;
		}
	}

	void tick() {
		if (over()) return;
		tick++;
		if (tick > timeout) {
			error = new AssertionError("Didn't succeed or fail within " + timeout + " ticks");
			if (until != null) try {
				until.run();
			} catch (AssertionError e) {
				error = e;
			}
			return;
		}
		for (Runnable r : new ArrayList<>(always)) if (!over()) guard(r);
		for (Later l : new ArrayList<>(later)) if (l.tick <= tick && later.remove(l) && !over()) guard(l.what);
		if (until != null && !over()) try {
			until.run();
			done = true;
		} catch (AssertionError ignored) {
			// not yet
		}
	}

	// ------------------------------------------------------------ outcome

	void succeed() {
		done = true;
	}

	void fail(String why) {
		throw new AssertionError(why);
	}

	void succeedWhen(Runnable r) {
		until = r;
	}

	void runAfterDelay(int ticks, Runnable r) {
		later.add(new Later(tick + ticks, r));
	}

	void onEachTick(Runnable r) {
		always.add(r);
	}

	// ------------------------------------------------------------ places

	ServerLevel getLevel() {
		return level;
	}

	BlockPos absolutePos(BlockPos p) {
		return origin.offset(p);
	}

	Vec3 absoluteVec(Vec3 v) {
		return v.add(Vec3.atLowerCornerOf(origin));
	}

	private AABB bounds() {
		return new AABB(origin.above(), origin.offset(8, 9, 8));
	}

	void forEveryBlockInStructure(Consumer<BlockPos> f) {
		for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 7, 8, 7)) f.accept(p);
	}

	// ------------------------------------------------------------ blocks

	void setBlock(BlockPos p, BlockState s) {
		level.setBlock(absolutePos(p), s, 3);
	}

	void setBlock(BlockPos p, Block b) {
		setBlock(p, b.defaultBlockState());
	}

	void setBlock(int x, int y, int z, BlockState s) {
		setBlock(new BlockPos(x, y, z), s);
	}

	void setBlock(int x, int y, int z, Block b) {
		setBlock(new BlockPos(x, y, z), b);
	}

	BlockState getBlockState(BlockPos p) {
		return level.getBlockState(absolutePos(p));
	}

	BlockEntity getBlockEntity(BlockPos p) {
		return level.getBlockEntity(absolutePos(p));
	}

	void assertBlockPresent(Block b, BlockPos p) {
		if (!getBlockState(p).is(b)) fail("Expected " + b + " at " + p + ", got " + getBlockState(p));
	}

	void assertBlockPresent(Block b, int x, int y, int z) {
		assertBlockPresent(b, new BlockPos(x, y, z));
	}

	<T extends Comparable<T>> void assertBlockProperty(BlockPos p, Property<T> property, T value) {
		BlockState s = getBlockState(p);
		if (!s.hasProperty(property) || !s.getValue(property).equals(value)) fail("Expected " + property + " to be " + value + " at " + p + ", got " + s);
	}

	void pulseRedstone(BlockPos p, int ticks) {
		setBlock(p, Blocks.REDSTONE_BLOCK);
		runAfterDelay(ticks, () -> setBlock(p, Blocks.AIR));
	}

	void useBlock(BlockPos p) {
		Kit.useBlock(this, p, Kit.survivor(this));
	}

	// ------------------------------------------------------------ entities

	<E extends Entity> E spawn(EntityType<E> type, BlockPos p) {
		E e = type.create(level);
		if (e == null) throw new AssertionError("Failed to create entity " + type);
		if (e instanceof Mob m) m.setPersistenceRequired();
		Vec3 at = Vec3.atBottomCenterOf(absolutePos(p));
		e.moveTo(at.x, at.y, at.z, e.yRot, e.xRot);
		level.addFreshEntity(e);
		return e;
	}

	<E extends Entity> E spawn(EntityType<E> type, int x, int y, int z) {
		return spawn(type, new BlockPos(x, y, z));
	}

	/** Physics still work, but nothing is done on the mob's own account. */
	<E extends Mob> E spawnWithNoFreeWill(EntityType<E> type, int x, int y, int z) {
		E e = spawn(type, x, y, z);
		try {
			var goals = GoalSelector.class.getDeclaredField("availableGoals");
			goals.setAccessible(true);
			for (Class<?> c = e.getClass(); c != Object.class; c = c.getSuperclass()) for (var f : c.getDeclaredFields()) if (f.getType() == GoalSelector.class) {
				f.setAccessible(true);
				((Collection<?>) goals.get(f.get(e))).clear();
			}
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError(ex);
		}
		return e;
	}

	ItemEntity spawnItem(Item item, float x, float y, float z) {
		Vec3 at = absoluteVec(new Vec3(x, y, z));
		ItemEntity e = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(item, 1));
		e.setDeltaMovement(0, 0, 0);
		level.addFreshEntity(e);
		return e;
	}

	void killAllEntities() {
		level.getEntitiesOfClass(Entity.class, bounds().inflate(1), e -> !(e instanceof Player)).forEach(Entity::kill);
	}

	void assertEntityPresent(EntityType<?> type) {
		if (level.getEntities(type, bounds(), Entity::isAlive).isEmpty()) fail("Expected " + type + " to exist");
	}

	void assertEntityNotPresent(EntityType<?> type) {
		if (!level.getEntities(type, bounds(), Entity::isAlive).isEmpty()) fail("Did not expect " + type + " to exist");
	}

	void assertItemEntityCountIs(Item item, BlockPos p, double range, int count) {
		int n = level.getEntities(EntityType.ITEM, new AABB(absolutePos(p)).inflate(range), Entity::isAlive).stream().map(ItemEntity::getItem).filter(s -> s.getItem() == item).mapToInt(ItemStack::getCount).sum();
		if (n != count) fail("Expected " + count + " " + item + " items to exist (found " + n + ")");
	}
}
