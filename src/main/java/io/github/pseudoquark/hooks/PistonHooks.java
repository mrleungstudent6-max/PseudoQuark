package io.github.pseudoquark.hooks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.*;
import io.github.pseudoquark.*;
import io.github.pseudoquark.block.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;

public final class PistonHooks {
	public static final Tag<Block> IMMOVABLE = net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("piston_immovable_tile_entities"));

	/** Implemented by the moving piston block entity: block entity data riding along with the moved state. */
	public interface Cargo {
		void pseudoquark$setCargo(CompoundTag tag);
	}

	private PistonHooks() {}

	public static boolean movable(BlockState s) {
		return Features.on("pistons_move_tile_entities") && !s.is(IMMOVABLE) && !(s.getBlock() instanceof PistonBaseBlock) && !s.is(Blocks.MOVING_PISTON);
	}

	/** Takes the data out of every block entity that is about to be pushed, so nothing is dropped or duplicated. */
	public static Map<BlockPos, CompoundTag> lift(Level level, List<BlockPos> toPush) {
		Map<BlockPos, CompoundTag> out = new HashMap<>();
		if (!Features.on("pistons_move_tile_entities")) return out;
		for (BlockPos pos : toPush) {
			BlockEntity be = level.getBlockEntity(pos);
			if (be == null) continue;
			out.put(pos.immutable(), be.save(new CompoundTag()));
			level.removeBlockEntity(pos);
		}
		return out;
	}

	/** Puts the data back, or spills the contents when the block could not be placed. */
	public static void land(Level level, BlockPos pos, BlockState moved, CompoundTag tag) {
		BlockState now = level.getBlockState(pos);
		if (now.is(moved.getBlock()) && level.getBlockEntity(pos) != null) {
			load(now, level.getBlockEntity(pos), tag);
			level.getBlockEntity(pos).setChanged();
			if (!level.isClientSide()) level.sendBlockUpdated(pos, now, now, 2);
		} else if (!level.isClientSide() && moved.getBlock() instanceof EntityBlock e) {
			BlockEntity be = e.newBlockEntity(level);
			if (be == null) return;
			be.setLevelAndPosition(level, pos);
			load(moved, be, tag);
			spill(level, pos, be);
		}
	}

	private static void load(BlockState state, BlockEntity be, CompoundTag tag) {
		// the saved place is the old one
		tag.putInt("x", be.getBlockPos().getX());
		tag.putInt("y", be.getBlockPos().getY());
		tag.putInt("z", be.getBlockPos().getZ());
		be.load(state, tag);
	}

	/** What the block entity would leave behind if its block had been broken. */
	private static void spill(Level level, BlockPos pos, BlockEntity be) {
		if (be instanceof ShulkerBoxBlockEntity) return;
		if (be instanceof Container c) Containers.dropContents(level, pos, c);
		else if (be instanceof CampfireBlockEntity c) Containers.dropContents(level, pos, c.getItems());
		else if (be instanceof LecternBlockEntity l) Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), l.getBook());
		if (be instanceof AbstractFurnaceBlockEntity f && level instanceof ServerLevel s) f.getRecipesToAwardAndPopExperience(s, Vec3.atCenterOf(pos));
	}

	private static boolean chain(BlockState s, Direction.Axis axis) {
		return s.getBlock() instanceof ChainBlock && s.getValue(BlockStateProperties.AXIS) == axis;
	}

	/** A chain ties together the two blocks its ends touch. */
	public static boolean chained(Level level, BlockPos a, BlockPos b) {
		if (!Features.on("chains_connect_blocks")) return false;
		BlockState sa = level.getBlockState(a), sb = level.getBlockState(b);
		Direction d = Direction.getNearest(b.getX() - a.getX(), b.getY() - a.getY(), b.getZ() - a.getZ());
		boolean ca = chain(sa, d.getAxis()), cb = chain(sb, d.getAxis());
		if (ca && cb) return true;
		return ca && holds(level, b, sb, d.getOpposite()) || cb && holds(level, a, sa, d);
	}

	private static boolean holds(Level level, BlockPos pos, BlockState s, Direction face) {
		return !s.isAir() && !(s.getBlock() instanceof ChainBlock) && (s.isFaceSturdy(level, pos, face, SupportType.CENTER) || s.getBlock() instanceof PostBlock || s.getBlock() instanceof Lantern);
	}

	/** The rod in front crushes what it is pushed into. */
	public static boolean drills(Level level, BlockPos target, Direction push) {
		if (!Features.on("iron_rod")) return false;
		BlockState rod = level.getBlockState(target.relative(push.getOpposite())), s = level.getBlockState(target);
		return rod.getBlock() instanceof IronRodBlock && rod.getValue(IronRodBlock.FACING) == push && !s.isAir() && s.getDestroySpeed(level, target) >= 0
			&& s.getPistonPushReaction() != PushReaction.BLOCK && (!s.getBlock().isEntityBlock() || movable(s)) && !(s.getBlock() instanceof PistonBaseBlock && s.getValue(PistonBaseBlock.EXTENDED));
	}
}
