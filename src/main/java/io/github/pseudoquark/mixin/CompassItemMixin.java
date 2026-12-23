package io.github.pseudoquark.mixin;

import net.minecraft.world.level.Level;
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

@Mixin(CompassItem.class)
abstract class CompassItemMixin {
	@Inject(method = "inventoryTick", at = @At("TAIL"))
	private void pseudoquark$target(ItemStack stack, Level level, Entity owner, int slot, boolean held, CallbackInfo ci) {
		if (level instanceof ServerLevel server) TweakHooks.compassTick(stack, server, owner);
	}
}
