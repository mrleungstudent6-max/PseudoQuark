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
import org.jetbrains.annotations.Nullable;

/** Crystal that keeps growing upwards deep underground until waxed. */
public class CorundumBlock extends HalfTransparentBlock {
	private final boolean grows;

	public CorundumBlock(boolean grows, BlockBehaviour.Properties p) {
		super(p);
		this.grows = grows;
	}

	@Override
	protected void randomTick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
		if (!grows || pos.getY() > 24 || !Features.on("corundum") || r.nextInt(5) != 0) return;
		int max = Features.opt("corundum", "max_height"), height = 1;
		if (!l.isEmptyBlock(pos.above())) return;
		while (height < max && l.getBlockState(pos.below(height)).is(TagKey.create(net.minecraft.core.registries.Registries.BLOCK, PseudoQuark.id("corundum")))) height++;
		if (height < max) l.setBlockAndUpdate(pos.above(), defaultBlockState());
		else l.setBlockAndUpdate(pos.above(), cluster(this).defaultBlockState());
	}

	public static Block cluster(Block corundum) {
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(corundum).getPath().replace("waxed_", "");
		return Content.block(id + "_cluster");
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath();
		boolean wax = grows && stack.is(Items.HONEYCOMB), strip = !grows && stack.is(ItemTags.AXES);
		if (!wax && !strip) return super.useItemOn(stack, s, l, pos, player, hand, hit);
		if (!l.isClientSide()) {
			l.setBlockAndUpdate(pos, Content.block(wax ? "waxed_" + id : id.substring(6)).defaultBlockState());
			if (wax) stack.consume(1, player);
			else stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
			l.levelEvent(wax ? 3003 : 3004, pos, 0);
		}
		return InteractionResult.SUCCESS;
	}
}
