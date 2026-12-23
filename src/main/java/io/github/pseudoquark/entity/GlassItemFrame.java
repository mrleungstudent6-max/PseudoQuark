package io.github.pseudoquark.entity;

import net.minecraft.nbt.*;
import io.github.pseudoquark.*;
import net.minecraft.core.*;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.phys.*;

/** Frame whose glass disappears once it holds something; clicks pass through to containers behind. */
public class GlassItemFrame extends ItemFrame {
	private static final EntityDataAccessor<Boolean> GLOWING = SynchedEntityData.defineId(GlassItemFrame.class, EntityDataSerializers.BOOLEAN);

	public GlassItemFrame(EntityType<? extends ItemFrame> type, Level level) {
		super(type, level);
	}

	public GlassItemFrame(Level level, BlockPos pos, Direction d, boolean glowing) {
		super(PqEntities.GLASS_FRAME, level);
		this.pos = pos;
		setDirection(d);
		entityData.set(GLOWING, glowing);
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(GLOWING, false);
	}

	public boolean isGlowing() {
		return entityData.get(GLOWING);
	}

	/** There is no frame to be drawn, only what is in it; the renderer adds the glass. */
	@Override
	public boolean isInvisible() {
		return true;
	}

	/** A standing or wall sign is a valid backing even though it has no sturdy face. */
	@Override
	public boolean survives() {
		return super.survives() || level.getBlockState(getPos().relative(getDirection().getOpposite())).getBlock() instanceof SignBlock;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (!player.isSecondaryUseActive() && !getItem().isEmpty() && Features.on("glass_item_frames")) {
			BlockPos behind = getPos().relative(getDirection().getOpposite());
			MenuProvider menu = level.getBlockState(behind).getMenuProvider(level, behind);
			if (menu != null) {
				if (level.isClientSide()) return InteractionResult.SUCCESS;
				return level.getBlockState(behind).use(level, player, hand, new BlockHitResult(Vec3.atCenterOf(behind), getDirection(), behind, false));
			}
		}
		return super.interact(player, hand);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level instanceof ServerLevel l) || tickCount % Math.max(1, Features.opt("glass_item_frames", "map_update_ticks")) != 0) return;
		ItemStack stack = getItem();
		if (!(stack.getItem() instanceof MapItem map)) return;
		var data = MapItem.getSavedData(stack, l);
		if (data == null || data.locked) return;
		for (ServerPlayer p : l.players()) if (p.distanceToSqr(this) < 64 * 64) {
			map.update(l, p, data);
			break;
		}
	}

	public Item frameItem() {
		return Content.item(isGlowing() ? "glowing_glass_item_frame" : "glass_item_frame");
	}

	/** Vanilla would drop its own frame. */
	@Override
	public ItemEntity spawnAtLocation(ItemLike item) {
		return super.spawnAtLocation(item == Items.ITEM_FRAME ? frameItem() : item);
	}

	/** From the packet that announces the frame to clients. */
	public void face(Direction d) {
		setDirection(d);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("glowing", isGlowing());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag in) {
		super.readAdditionalSaveData(in);
		entityData.set(GLOWING, in.getBoolean("glowing"));
	}
}
