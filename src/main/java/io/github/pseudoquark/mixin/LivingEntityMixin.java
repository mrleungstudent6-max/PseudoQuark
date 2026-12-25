package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin extends Entity {
	LivingEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@ModifyReturnValue(method = "rideableUnderWater", at = @At("RETURN"))
	private boolean pseudoquark$stay(boolean original) {
		return original || (Object) this instanceof AbstractHorse && Features.on("swimming_horses");
	}

	@ModifyReturnValue(method = "onClimbable", at = @At("RETURN"))
	private boolean pseudoquark$hollow(boolean original) {
		return original || !isSpectator() && BuildingHooks.climbsHollow(((LivingEntity) (Object) this).getFeetBlockState());
	}

	@WrapOperation(method = "trapdoorUsableAsLadder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
	private boolean pseudoquark$anyLadder(BlockState state, Block block, Operation<Boolean> op) {
		return op.call(state, block) || state.getBlock() instanceof LadderBlock;
	}

	@ModifyVariable(method = "calculateFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float pseudoquark$safer(float distance) {
		if (!Features.on("safer_creatures")) return distance;
		Object self = this;
		return self instanceof Slime ? 0 : self instanceof Rabbit ? distance - Features.opt("safer_creatures", "height_reduction") : distance;
	}

	/** Endermen that land on a myalite crystal are carried along the viaduct. */
	@ModifyReturnValue(method = "randomTeleport(DDDZ)Z", at = @At("RETURN"))
	private boolean pseudoquark$viaduct(boolean moved) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (moved && self.getType() == EntityType.ENDERMAN && self.level.getBlockState(self.blockPosition().below()).is(Content.block("myalite_crystal"))) {
			net.minecraft.world.phys.Vec3 out = io.github.pseudoquark.world.WorldHooks.follow(self.level, self.blockPosition().below(), self.getRandom());
			if (out != null) self.teleportTo(out.x, out.y, out.z);
		}
		return moved;
	}

	@Unique
	private net.minecraft.world.item.ItemStack pseudoquark$eaten;
	@Unique
	private net.minecraft.world.InteractionHand pseudoquark$eatingHand;

	@Inject(method = "completeUsingItem", at = @At("HEAD"))
	private void pseudoquark$beforeBite(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!(self instanceof net.minecraft.server.level.ServerPlayer) || self.getUseItem() != self.getItemInHand(self.getUsedItemHand())) return;
		pseudoquark$eaten = self.getUseItem().copy();
		pseudoquark$eatingHand = self.getUsedItemHand();
	}

	@Inject(method = "completeUsingItem", at = @At("RETURN"))
	private void pseudoquark$afterBite(CallbackInfo ci) {
		net.minecraft.world.item.ItemStack eaten = pseudoquark$eaten;
		pseudoquark$eaten = null;
		if (eaten != null && (Object) this instanceof net.minecraft.server.level.ServerPlayer p) Inventories.ateLast(p, pseudoquark$eatingHand, eaten);
	}

	@Inject(method = "travel", at = @At("HEAD"))
	private void pseudoquark$swim(net.minecraft.world.phys.Vec3 input, CallbackInfo ci) {
		TweakHooks.swim((LivingEntity) (Object) this);
	}
}
