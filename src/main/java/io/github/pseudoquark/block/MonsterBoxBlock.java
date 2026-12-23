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
import org.jspecify.annotations.Nullable;

public class MonsterBoxBlock extends Block implements EntityBlock {
	public MonsterBoxBlock(BlockBehaviour.Properties p) {
		super(p);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
		return new Entity(pos, s);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
		return l.isClientSide() ? null : (level, pos, state, be) -> ((Entity) be).tick((ServerLevel) level);
	}

	public static class Entity extends BlockEntity {
		private int fuse = -1;

		public Entity(BlockPos pos, BlockState s) {
			super(PqBlockEntities.MONSTER_BOX, pos, s);
		}

		void tick(ServerLevel l) {
			if (l.getDifficulty() == Difficulty.PEACEFUL || !Features.on("monster_boxes")) return;
			Vec3 c = Vec3.atCenterOf(worldPosition);
			if (fuse < 0) {
				if (l.getNearestPlayer(c.x, c.y, c.z, Features.opt("monster_boxes", "activation_range") + 0.5, true) == null) return;
				fuse = 40;
				l.playSound(null, worldPosition, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 0.6F, 0.6F);
			}
			l.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 2, 0.45, 0.45, 0.45, 0);
			if (--fuse > 0) return;
			EntityType<?>[] pool = {EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER, EntityTypes.WITCH};
			int n = 5 + l.getRandom().nextInt(4);
			l.destroyBlock(worldPosition, false);
			for (int i = 0; i < n; i++) {
				net.minecraft.world.entity.Entity e = pool[l.getRandom().nextInt(i == 0 ? 5 : 4)].spawn(l, worldPosition, EntitySpawnReason.SPAWNER);
				if (e != null) {
					e.setAttached(PqAttachments.FROM_MONSTER_BOX, true);
					e.setDeltaMovement((l.getRandom().nextDouble() - 0.5) * 0.6, 0.35, (l.getRandom().nextDouble() - 0.5) * 0.6);
				}
			}
		}
	}
}
