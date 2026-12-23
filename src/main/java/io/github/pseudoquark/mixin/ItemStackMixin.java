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
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@WrapMethod(method = "applyDamage")
	private void pseudoquark$broke(int damage, ServerPlayer player, Consumer<ItemStack> onBreak, Operation<Void> op) {
		ItemStack self = (ItemStack) (Object) this;
		if (player == null || damage < self.getMaxDamage()) {
			op.call(damage, player, onBreak);
			return;
		}
		ItemStack old = self.copy();
		InteractionHand hand = player.getMainHandItem() == self ? InteractionHand.MAIN_HAND : player.getOffhandItem() == self ? InteractionHand.OFF_HAND : null;
		op.call(damage, player, onBreak);
		if (hand != null && self.isEmpty()) Inventories.ranOut(player, hand, old);
	}
}
