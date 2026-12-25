package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.pseudoquark.entity.GlassItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow
	public HitResult hitResult;
	@Shadow
	public LocalPlayer player;

	@Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$keys(CallbackInfo ci) {
		Minecraft self = (Minecraft) (Object) this;
		if (CameraMode.active) {
			CameraMode.handleKeys(self);
			ci.cancel();
		} else if (PqHud.rows) PqHud.handleKeys(self);
	}

	@Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$leaveCamera(boolean suppress, CallbackInfo ci) {
		if (!CameraMode.active) return;
		CameraMode.stop();
		ci.cancel();
	}

	@Inject(method = "startAttack", at = @At("HEAD"))
	private void pseudoquark$throughGrass(CallbackInfo ci) {
		EntityHitResult hit = AttackThrough.find((Minecraft) (Object) this);
		if (hit != null) hitResult = hit;
	}

	/** A click lasts longer than one tick; the grass in front should outlive it. */
	@ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
	private boolean pseudoquark$keepGrass(boolean down) {
		return down && AttackThrough.find((Minecraft) (Object) this) == null;
	}

	@Inject(method = "startUseItem", at = @At("HEAD"))
	private void pseudoquark$reach(CallbackInfo ci) {
		BlockHitResult hit = Reach.find((Minecraft) (Object) this);
		if (hit != null) hitResult = hit;
	}

	/** The glass frames count as vanilla's own. */
	@ModifyExpressionValue(method = "pickBlock", at = @At(value = "FIELD", target = "Lnet/minecraft/world/item/Items;ITEM_FRAME:Lnet/minecraft/world/item/Item;"))
	private Item pseudoquark$glassFrame(Item vanilla) {
		return hitResult instanceof EntityHitResult && ((EntityHitResult) hitResult).getEntity() instanceof GlassItemFrame ? ((GlassItemFrame) ((EntityHitResult) hitResult).getEntity()).frameItem() : vanilla;
	}

	/** The game picks whatever is aimed at, so it only has to be told about the block further away. */
	@Inject(method = "pickBlock", at = @At("HEAD"))
	private void pseudoquark$farPick(CallbackInfo ci) {
		if (hitResult != null && hitResult.getType() != HitResult.Type.MISS || player == null || !Features.on("long_range_pick_block")) return;
		Vec3 eye = player.getEyePosition(1);
		BlockHitResult hit = player.level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(Features.opt("long_range_pick_block", "range"))), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) return;
		hitResult = hit;
	}
}
