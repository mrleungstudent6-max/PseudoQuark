package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.Content;
import io.github.pseudoquark.hooks.TweakHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Item.class)
abstract class ItemMixin {
	/** Clocks have no class of their own. */
	@Inject(method = "inventoryTick", at = @At("HEAD"))
	private void pseudoquark$clock(ItemStack stack, Level level, Entity owner, int slot, boolean held, CallbackInfo ci) {
		if (stack.getItem() == Items.CLOCK && level instanceof ServerLevel server) TweakHooks.compassTick(stack, server, owner);
	}

	@ModifyReturnValue(method = "allowdedIn", at = @At("RETURN"))
	private boolean pseudoquark$listed(boolean allowed) {
		return allowed && Content.listed((Item) (Object) this);
	}
}
