package io.github.pseudoquark.hooks;

import com.mojang.serialization.MapCodec;
import io.github.pseudoquark.*;
import io.github.pseudoquark.block.*;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.item.v1.BlockTransformerHelper;
import net.minecraft.core.*;
import net.minecraft.core.dispenser.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class BuildingHooks {
	private BuildingHooks() {}

	/** Fallback for block items without a behaviour of their own: place, or keep the item. */
	private enum PlaceAny implements DispenseBehavior {
		INSTANCE;

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
			if (stack.getItem() instanceof BlockItem b && b.getBlock() instanceof RopeBlock rope && source.level().getBlockState(front).is(rope)) {
				if (!rope.extend(source.level(), front)) return DispenseResult.stoppingFailure();
				stack.shrink(1);
				return DispenseResult.success(stack);
			}
			DispenseResult r = PlaceBlockDispenseBehavior.INSTANCE.execute(source, stack);
			return r.shouldStop() ? r : DispenseResult.stoppingFailure();
		}

		@Override
		public MapCodec<? extends DispenseBehavior> codec() {
			return PlaceBlockDispenseBehavior.MAP_CODEC;
		}
	}

	public static List<DispenseBehavior> dispense(ItemStack stack, List<DispenseBehavior> original) {
		if (!Features.on("dispensers_place_blocks") || !(stack.getItem() instanceof BlockItem) || stack.getItem() instanceof GameMasterBlockItem) return original;
		for (DispenseBehavior b : original) if (!(b instanceof DropItemDispenseBehavior || b instanceof EquipSulfurCubeDispenseBehavior)) return original;
		List<DispenseBehavior> out = new ArrayList<>(original);
		out.removeIf(b -> b instanceof DropItemDispenseBehavior);
		out.add(PlaceAny.INSTANCE);
		return out;
	}

	/** Ladders may hang from a ladder of the same orientation. */
	public static boolean hangs(BlockState s, LevelReader l, BlockPos pos) {
		BlockState up = l.getBlockState(pos.above());
		return up.getBlock() instanceof LadderBlock && up.getValue(LadderBlock.FACING) == s.getValue(LadderBlock.FACING)
			&& (s.is(Content.block("iron_ladder")) || Features.on("enhanced_ladders") || Features.on("variant_ladders"));
	}

	public static boolean climbsHollow(BlockState s) {
		return s.getBlock() instanceof SimpleBlocks.HollowLog && s.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y && Features.on("hollow_logs");
	}

	/** Sneaking against a low opening makes the player crawl. */
	public static boolean wantsToCrawl(Player p) {
		if (!p.isShiftKeyDown() || p.isPassenger() || p.isInWater() || p.getAbilities().flying) return false;
		Direction d = p.getDirection();
		BlockPos ahead = BlockPos.containing(p.position().add(d.getStepX() * 0.6, 0.2, d.getStepZ() * 0.6));
		if (ahead.equals(p.blockPosition())) return false;
		BlockState s = p.level().getBlockState(ahead);
		if (s.getBlock() instanceof SimpleBlocks.HollowLog) return s.getValue(RotatedPillarBlock.AXIS) == d.getAxis() && Features.on("hollow_logs");
		return s.getBlock() instanceof SimpleBlocks.Grate && Features.on("iron_grate");
	}

	/** Animals do not walk over grates (unless led) and never climb on a feeding trough. */
	public static boolean avoids(Mob mob, BlockState floor) {
		if (!(mob instanceof Animal a)) return false;
		if (floor.getBlock() instanceof TroughBlock) return true;
		return floor.getBlock() instanceof SimpleBlocks.Grate && !(a.isLeashed() && Features.opt("iron_grate", "leashed_animals_pass") != 0);
	}

	public static void init() {
		for (Content.Entry e : Content.ENTRIES.values()) if (e.json().has("strip")) BlockTransformerHelper.registerStripping(e.block(), Content.block(e.json().get("strip").getAsString()));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			BlockPos pos = hit.getBlockPos();
			BlockState s = level.getBlockState(pos);
			if (stack.is(Items.SHEARS) && s.is(Blocks.VINE) && !level.getBlockState(pos.below()).is(Blocks.VINE) && Features.on("shear_vine_tips") && player.mayBuild() && level.mayInteract(player, pos)) {
				if (!level.isClientSide()) {
					level.setBlock(pos, Content.block("cut_vine").withPropertiesOf(s), 3);
					level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1, 1);
					stack.hurtAndBreak(1, player, hand);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}
}
