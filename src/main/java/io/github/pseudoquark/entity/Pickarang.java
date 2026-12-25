package io.github.pseudoquark.entity;

import net.minecraft.nbt.*;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Flies out, mines what it hits with the thrown stack as the tool, then brings the drops home. */
public class Pickarang extends ThrowableItemProjectile {
	private int age, broken;
	private boolean returning;
	private final List<ItemStack> cargo = new ArrayList<>();

	public Pickarang(EntityType<? extends Pickarang> type, Level level) {
		super(type, level);
	}

	public Pickarang(Level level, LivingEntity owner, ItemStack stack) {
		super(PqEntities.PICKARANG, owner, level);
		setItem(stack);
	}

	private int ench(ResourceKey<Enchantment> key) {
		return EnchantmentHelper.getItemEnchantmentLevel(registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), getItem());
	}

	@Override
	protected Item getDefaultItem() {
		return Content.item("pickarang");
	}

	@Override
	protected double getDefaultGravity() {
		return 0;
	}

	@Override
	public void tick() {
		if (!returning) {
			super.tick();
		} else {
			baseTick();
			noPhysics = true;
		}
		if (!(level() instanceof ServerLevel server)) {
			if (returning) setPos(position().add(getDeltaMovement()));
			return;
		}
		age++;
		if (age % 6 == 1) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.3F, 1.6F);
		for (ItemEntity e : server.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1.2))) {
			if (e.isAlive() && cargo.size() < 27 && !e.hasPickUpDelay()) {
				cargo.add(e.getItem().copy());
				e.discard();
			}
		}
		Entity owner = getOwner();
		if (!returning && (age > 60 || owner == null || distanceToSqr(owner) > Math.pow(Features.opt("pickarang", "range"), 2))) returning = true;
		if (!returning) return;
		if (!(owner instanceof Player p) || !p.isAlive() || p.level() != server || age > 1200) {
			dropAll(server, null);
			return;
		}
		Vec3 to = p.getEyePosition().subtract(0, 0.4, 0).subtract(position());
		if (to.lengthSqr() < 2.25) {
			dropAll(server, p);
			return;
		}
		setDeltaMovement(to.normalize().scale(Math.min(to.length(), 0.8 + ench(Enchantments.EFFICIENCY) * 0.12)));
		setPos(position().add(getDeltaMovement()));
	}

	private void give(ServerLevel l, Player p, ItemStack s) {
		if (s.isEmpty()) return;
		if (p == null) spawnAtLocation(s);
		else if (!p.getInventory().add(s)) p.drop(s, false);
	}

	private void dropAll(ServerLevel l, Player p) {
		if (isRemoved()) return;
		ItemStack self = getItem().copy();
		if (!self.isEmpty() && !(p != null && p.hasInfiniteMaterials())) {
			if (p != null && p.getMainHandItem().isEmpty()) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, self);
			else give(l, p, self);
		}
		for (ItemStack s : cargo) give(l, p, s);
		cargo.clear();
		discard();
	}

	/** Nothing is lost if the entity is killed or unloaded for good. */
	@Override
	public void kill() {
		if (level() instanceof ServerLevel l) dropAll(l, null);
		else super.kill();
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		if (!(level() instanceof ServerLevel l) || hit.getEntity() == getOwner()) return;
		hit.getEntity().hurt(damageSources().thrown(this, getOwner()), 5);
		wear(l);
		returning = true;
	}

	private void wear(ServerLevel l) {
		ItemStack s = getItem().copy();
		s.hurtAndBreak(1, l, getOwner() instanceof ServerPlayer sp ? sp : null, i -> {
			for (ItemStack c : cargo) spawnAtLocation(c);
			cargo.clear();
			playSound(SoundEvents.ITEM_BREAK, 1, 1);
			discard();
		});
		if (!isRemoved()) setItem(s);
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		if (!(level() instanceof ServerLevel l)) return;
		BlockPos pos = hit.getBlockPos();
		BlockState s = l.getBlockState(pos);
		float hardness = s.getDestroySpeed(l, pos);
		boolean can = getOwner() instanceof ServerPlayer p && p.mayBuild() && l.mayInteract(p, pos) && !p.blockActionRestricted(l, pos, p.gameMode.getGameModeForPlayer())
			&& hardness >= 0 && hardness <= 5 + ench(Enchantments.EFFICIENCY) * 9 && (!s.requiresCorrectToolForDrops() || new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(s));
		if (!can) {
			playSound(SoundEvents.ANVIL_LAND, 0.2F, 2);
			returning = true;
			return;
		}
		Block.dropResources(s, l, pos, l.getBlockEntity(pos), getOwner(), getItem());
		l.destroyBlock(pos, false, getOwner());
		// what just dropped comes along at once: it is on its way back before the drops could be picked up the usual way
		for (ItemEntity e : l.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1))) {
			if (e.isAlive() && e.tickCount == 0 && cargo.size() < 27) {
				cargo.add(e.getItem().copy());
				e.discard();
			}
		}
		wear(l);
		if (++broken > ench(Enchantments.PIERCING)) returning = true;
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag out) {
		super.addAdditionalSaveData(out);
		out.putInt("age", age);
		out.putInt("broken", broken);
		out.putBoolean("returning", returning);
		out.put("cargo", ItemStack.CODEC.listOf().encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), List.copyOf(cargo)).getOrThrow());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag in) {
		super.readAdditionalSaveData(in);
		age = in.getInt("age");
		broken = in.getInt("broken");
		returning = in.getBoolean("returning");
		cargo.clear();
		if (in.contains("cargo")) ItemStack.CODEC.listOf().parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), in.get("cargo")).resultOrPartial(PseudoQuark.LOG::error).ifPresent(cargo::addAll);
	}
}
