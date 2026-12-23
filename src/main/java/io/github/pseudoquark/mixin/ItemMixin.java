package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Item.class)
abstract class ItemMixin {
	/** Clocks and recovery compasses have no class of their own. */
	@Inject(method = "inventoryTick", at = @At("HEAD"))
	private void pseudoquark$used(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot, CallbackInfo ci) {
		if (stack.is(Items.CLOCK) || stack.is(Items.RECOVERY_COMPASS)) TweakHooks.compassTick(stack, level, owner);
	}
}
