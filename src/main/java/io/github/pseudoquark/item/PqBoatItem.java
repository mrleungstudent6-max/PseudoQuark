package io.github.pseudoquark.item;

import net.minecraft.core.*;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.core.BlockSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.*;

/** Places a boat of one of our own woods; the game's item only knows its own. */
public class PqBoatItem extends Item {
	private final EntityType<Boat> type;

	PqBoatItem(EntityType<Boat> type, Properties p) {
		super(p);
		this.type = type;
	}

	private static Boat boat(EntityType<Boat> type, Level level, double x, double y, double z, ItemStack stack) {
		Boat b = type.create(level);
		b.setPos(x, y, z);
		b.xo = x;
		b.yo = y;
		b.zo = z;
		if (stack.hasCustomHoverName()) b.setCustomName(stack.getHoverName());
		return b;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
		ItemStack stack = p.getItemInHand(hand);
		HitResult hit = getPlayerPOVHitResult(level, p, ClipContext.Fluid.ANY);
		if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
		Vec3 eye = p.getEyePosition(1), reach = p.getViewVector(1).scale(5);
		for (Entity e : level.getEntities(p, p.getBoundingBox().expandTowards(reach).inflate(1), e -> !e.isSpectator() && e.isPickable()))
			if (e.getBoundingBox().inflate(e.getPickRadius()).contains(eye)) return InteractionResultHolder.pass(stack);
		Boat b = boat(type, level, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, stack);
		b.setYRot(p.getYRot());
		if (!level.noCollision(b, b.getBoundingBox())) return InteractionResultHolder.fail(stack);
		if (!level.isClientSide) {
			level.addFreshEntity(b);
			level.gameEvent(p, GameEvent.ENTITY_PLACE, new net.minecraft.core.BlockPos(hit.getLocation()));
			if (!p.getAbilities().instabuild) stack.shrink(1);
		}
		p.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	/** Dispensers launch it onto water, and drop it anywhere else. */
	static class Dispense extends DefaultDispenseItemBehavior {
		private final EntityType<Boat> type;

		Dispense(EntityType<Boat> type) {
			this.type = type;
		}

		@Override
		public ItemStack execute(BlockSource src, ItemStack stack) {
			Direction d = src.getBlockState().getValue(DispenserBlock.FACING);
			Level level = src.getLevel();
			BlockPos at = src.getPos().relative(d);
			boolean in = level.getFluidState(at).is(FluidTags.WATER);
			if (!in && (!level.getBlockState(at).isAir() || !level.getFluidState(at.below()).is(FluidTags.WATER))) return super.execute(src, stack);
			double out = 0.5625 + type.getWidth() / 2;
			Boat b = boat(type, level, src.getPos().getX() + 0.5 + d.getStepX() * out, src.getPos().getY() + 0.5 + d.getStepY() * 1.125 + (in ? 1 : 0), src.getPos().getZ() + 0.5 + d.getStepZ() * out, stack);
			b.setYRot(d.toYRot());
			level.addFreshEntity(b);
			stack.shrink(1);
			return stack;
		}
	}
}
