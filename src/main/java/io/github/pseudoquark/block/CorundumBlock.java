package io.github.pseudoquark.block;

import io.github.pseudoquark.*;
import io.github.pseudoquark.entity.*;
import io.github.pseudoquark.item.ItemData;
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

/** Crystal that keeps growing upwards deep underground until waxed. */
public class CorundumBlock extends HalfTransparentBlock {
	private final boolean grows;

	public CorundumBlock(boolean grows, BlockBehaviour.Properties p) {
		super(p);
		this.grows = grows;
	}

	@Override
	public void randomTick(BlockState s, ServerLevel l, BlockPos pos, Random r) {
		if (!grows || pos.getY() > 24 || !Features.on("corundum") || r.nextInt(5) != 0) return;
		int max = Features.opt("corundum", "max_height"), height = 1;
		if (!l.isEmptyBlock(pos.above())) return;
		while (height < max && l.getBlockState(pos.below(height)).is(net.fabricmc.fabric.api.tag.TagRegistry.block(PseudoQuark.id("corundum")))) height++;
		if (height < max) l.setBlockAndUpdate(pos.above(), defaultBlockState());
		else l.setBlockAndUpdate(pos.above(), cluster(this).defaultBlockState());
	}

	public static Block cluster(Block corundum) {
		String id = net.minecraft.core.Registry.BLOCK.getKey(corundum).getPath().replace("waxed_", "");
		return Content.block(id + "_cluster");
	}

	@Override
	public InteractionResult use(BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		String id = net.minecraft.core.Registry.BLOCK.getKey(this).getPath();
		ItemStack stack = player.getItemInHand(hand);
		boolean wax = grows && stack.getItem() == Items.HONEYCOMB, strip = !grows && stack.getItem() instanceof AxeItem;
		if (!wax && !strip) return super.use(s, l, pos, player, hand, hit);
		if (!l.isClientSide()) {
			l.setBlockAndUpdate(pos, Content.block(wax ? "waxed_" + id : id.substring(6)).defaultBlockState());
			if (wax) ItemData.consume(stack, 1, player);
			else ItemData.hurt(stack, 1, player, hand);
			l.playSound(null, pos, wax ? SoundEvents.HONEY_BLOCK_PLACE : SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1, 1);
			((ServerLevel) l).sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0);
		}
		return InteractionResult.sidedSuccess(l.isClientSide());
	}
}
