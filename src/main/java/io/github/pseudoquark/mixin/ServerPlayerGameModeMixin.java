package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
	@WrapMethod(method = "useItemOn")
	private InteractionResult pseudoquark$usedOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> op) {
		ItemStack old = stack.copy();
		InteractionResult r = op.call(player, level, stack, hand, hit);
		if (!old.isEmpty() && player.getItemInHand(hand).isEmpty() && stack.isEmpty()) Inventories.ranOut(player, hand, old);
		return r;
	}

	@WrapMethod(method = "useItem")
	private InteractionResult pseudoquark$used(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, Operation<InteractionResult> op) {
		ItemStack old = stack.copy();
		InteractionResult r = op.call(player, level, stack, hand);
		if (!old.isEmpty() && player.getItemInHand(hand).isEmpty() && stack.isEmpty()) Inventories.ranOut(player, hand, old);
		return r;
	}
}
