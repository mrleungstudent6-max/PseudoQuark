package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@WrapMethod(method = "applyDamage(ILnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V")
	private void pseudoquark$broke(int damage, ServerPlayer player, Consumer<net.minecraft.world.item.Item> onBreak, Operation<Void> op) {
		pseudoquark$watch(damage, player, () -> op.call(damage, player, onBreak));
	}

	/** NeoForge does the work in an overload for any living thing. */
	@WrapMethod(method = "applyDamage(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V", require = 0)
	private void pseudoquark$brokeAny(int damage, LivingEntity entity, Consumer<net.minecraft.world.item.Item> onBreak, Operation<Void> op) {
		pseudoquark$watch(damage, entity instanceof ServerPlayer p ? p : null, () -> op.call(damage, entity, onBreak));
	}

	@Unique
	private void pseudoquark$watch(int damage, ServerPlayer player, Runnable go) {
		ItemStack self = (ItemStack) (Object) this;
		if (player == null || damage < self.getMaxDamage()) {
			go.run();
			return;
		}
		ItemStack old = self.copy();
		InteractionHand hand = player.getMainHandItem() == self ? InteractionHand.MAIN_HAND : player.getOffhandItem() == self ? InteractionHand.OFF_HAND : null;
		go.run();
		if (hand != null && self.isEmpty()) Inventories.ranOut(player, hand, old);
	}
}
