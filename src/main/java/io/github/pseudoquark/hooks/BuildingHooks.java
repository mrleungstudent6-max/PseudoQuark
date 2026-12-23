package io.github.pseudoquark.hooks;

import io.github.pseudoquark.item.ItemData;
import io.github.pseudoquark.platform.*;
import io.github.pseudoquark.*;
import io.github.pseudoquark.block.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.dispenser.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class BuildingHooks {
	/** Further bookshelves that feed an enchanting table. */
	public static final Tag<Block> BOOKSHELVES = net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("bookshelves"));

	private BuildingHooks() {}

	/** Fallback for block items without a behaviour of their own: place, or keep the item. */
	private static final class PlaceAny extends ShulkerBoxDispenseBehavior {
		static final PlaceAny INSTANCE = new PlaceAny();

		@Override
		protected ItemStack execute(BlockSource source, ItemStack stack) {
			BlockPos front = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
			if (stack.getItem() instanceof BlockItem b && b.getBlock() instanceof RopeBlock rope && source.getLevel().getBlockState(front).is(rope)) {
				setSuccess(rope.extend(source.getLevel(), front));
				if (isSuccess()) stack.shrink(1);
				return stack;
			}
			return super.execute(source, stack);
		}
	}

	public static DispenseItemBehavior dispense(ItemStack stack, DispenseItemBehavior original) {
		if (!Features.on("dispensers_place_blocks") || !(stack.getItem() instanceof BlockItem) || stack.getItem() instanceof GameMasterBlockItem) return original;
		return original.getClass() == DefaultDispenseItemBehavior.class ? PlaceAny.INSTANCE : original;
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
		if (!p.isShiftKeyDown() || p.isPassenger() || p.isInWater() || p.abilities.flying) return false;
		Direction d = p.getDirection();
		BlockPos ahead = new BlockPos(p.position().add(d.getStepX() * 0.6, 0.2, d.getStepZ() * 0.6));
		if (ahead.equals(p.blockPosition())) return false;
		BlockState s = p.level.getBlockState(ahead);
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
		for (Content.Entry e : Content.ENTRIES.values()) if (e.json().has("strip")) Platform.strippable(e.block(), Content.block(e.json().get("strip").getAsString()));
		Hooks.USE_BLOCK.add((player, level, hand, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			BlockPos pos = hit.getBlockPos();
			BlockState s = level.getBlockState(pos);
			if (stack.getItem() == Items.SHEARS && s.is(Blocks.VINE) && !level.getBlockState(pos.below()).is(Blocks.VINE) && Features.on("shear_vine_tips") && player.mayBuild() && level.mayInteract(player, pos)) {
				if (!level.isClientSide()) {
					BlockState cut = Content.block("cut_vine").defaultBlockState();
					for (BooleanProperty side : VineBlock.PROPERTY_BY_DIRECTION.values()) cut = cut.setValue(side, s.getValue(side));
					level.setBlock(pos, cut, 3);
					level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1, 1);
					ItemData.hurt(stack, 1, player, hand);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}
}
