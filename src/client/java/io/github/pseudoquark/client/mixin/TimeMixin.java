package io.github.pseudoquark.client.mixin;

import io.github.pseudoquark.Features;
import io.github.pseudoquark.item.PqItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.Time;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Time.class)
abstract class TimeMixin {
	/** A clock nobody has held yet shows no time. */
	@Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$hidden(ItemStack stack, ClientLevel level, int seed, ItemOwner owner, CallbackInfoReturnable<Float> cir) {
		if (Features.on("compasses_work_everywhere") && Features.opt("compasses_work_everywhere", "hide_uncrafted") != 0 && !stack.has(PqItems.ACTIVATED)) cir.setReturnValue(0F);
	}
}
