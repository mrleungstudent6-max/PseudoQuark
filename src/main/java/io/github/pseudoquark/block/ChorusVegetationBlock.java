package io.github.pseudoquark.block;

import com.mojang.serialization.MapCodec;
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

/** End plant that hops around: on random ticks, when stepped on, when wetted and when fertilised. */
public class ChorusVegetationBlock extends VegetationBlock implements BonemealableBlock {
	public static final MapCodec<ChorusVegetationBlock> CODEC = simpleCodec(ChorusVegetationBlock::new);

	public ChorusVegetationBlock(BlockBehaviour.Properties p) {
		super(p);
	}

	@Override
	protected MapCodec<ChorusVegetationBlock> codec() {
		return CODEC;
	}

	@Override
	protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos pos) {
		return s.is(Blocks.END_STONE) || s.is(Content.block("myalite"));
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
		return Block.box(2, 0, 2, 14, 13, 14);
	}

	private boolean nearWater(LevelReader l, BlockPos pos) {
		for (Direction d : Direction.values()) if (l.getFluidState(pos.relative(d)).is(FluidTags.WATER)) return true;
		return false;
	}

	private boolean teleport(ServerLevel l, BlockPos pos, BlockState s, boolean copy) {
		RandomSource r = l.getRandom();
		int range = Features.opt("chorus_vegetation", "teleport_range");
		for (int i = 0; i < 32; i++) {
			BlockPos to = pos.offset(r.nextInt(range * 2 + 1) - range, r.nextInt(5) - 2, r.nextInt(range * 2 + 1) - range);
			if (!l.isLoaded(to) || !l.isEmptyBlock(to) || !s.canSurvive(l, to) || nearWater(l, to)) continue;
			if (!copy) l.removeBlock(pos, false);
			l.setBlockAndUpdate(to, s);
			l.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 16, 0.2, 0.2, 0.2, 0.4);
			l.sendParticles(ParticleTypes.REVERSE_PORTAL, to.getX() + 0.5, to.getY() + 0.3, to.getZ() + 0.5, 16, 0.2, 0.2, 0.2, 0.05);
			l.playSound(null, to, SoundEvents.CHORUS_FLOWER_GROW, SoundSource.BLOCKS, 0.4F, 1.4F);
			if (!copy && r.nextInt(100) < Features.opt("chorus_vegetation", "endermite_chance")) EntityType.ENDERMITE.spawn(l, pos, EntitySpawnReason.TRIGGERED);
			return true;
		}
		return false;
	}

	@Override
	protected void randomTick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {
		if (Features.on("chorus_vegetation") && r.nextInt(20) == 0) teleport(l, pos, s, false);
	}

	@Override
	protected void entityInside(BlockState s, Level l, BlockPos pos, net.minecraft.world.entity.Entity e, InsideBlockEffectApplier a, boolean precise) {
		if (l instanceof ServerLevel server && e instanceof LivingEntity && !(e instanceof net.minecraft.world.entity.monster.Endermite) && Features.on("chorus_vegetation")) teleport(server, pos, s, false);
	}

	@Override
	protected void neighborChanged(BlockState s, Level l, BlockPos pos, Block b, @Nullable Orientation o, boolean moved) {
		if (l instanceof ServerLevel server && nearWater(l, pos)) teleport(server, pos, s, false);
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader l, BlockPos pos, BlockState s) {
		return true;
	}

	@Override
	public boolean isBonemealSuccess(Level l, RandomSource r, BlockPos pos, BlockState s) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel l, RandomSource r, BlockPos pos, BlockState s) {
		for (int i = 0, n = 2 + r.nextInt(3); i < n; i++) teleport(l, pos, s, true);
		teleport(l, pos, s, false);
	}
}
