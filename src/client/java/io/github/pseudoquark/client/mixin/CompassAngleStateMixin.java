package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import io.github.pseudoquark.item.PqItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(CompassAngleState.class)
abstract class CompassAngleStateMixin {
	@ModifyExpressionValue(method = "calculate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/properties/numeric/CompassAngleState$CompassTarget;get(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/ItemOwner;)Lnet/minecraft/core/GlobalPos;"))
	private GlobalPos pseudoquark$target(GlobalPos vanilla, ItemStack stack) {
		GlobalPos own = Features.on("compasses_work_everywhere") ? stack.get(PqItems.COMPASS_TARGET) : null;
		return own != null ? own : vanilla;
	}

	/** A compass nobody has used yet shows no direction. */
	@Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$hidden(ItemStack stack, ClientLevel level, int seed, ItemOwner owner, CallbackInfoReturnable<Float> cir) {
		if (Features.on("compasses_work_everywhere") && Features.opt("compasses_work_everywhere", "hide_uncrafted") != 0 && !stack.has(PqItems.ACTIVATED) && !stack.has(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER)) cir.setReturnValue(0F);
	}
}
