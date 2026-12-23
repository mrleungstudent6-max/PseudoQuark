package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(FireworkRocketItem.class)
abstract class FireworkRocketItemMixin {
	@Inject(method = "use", at = @At("HEAD"))
	private void pseudoquark$launch(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<net.minecraft.world.item.ItemStack>> cir) {
		TweakHooks.launch(player);
	}
}
