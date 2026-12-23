package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LoomMenu.class)
abstract class LoomMenuMixin {
	@Shadow
	@Final
	Slot bannerSlot;
	@Shadow
	@Final
	private Slot resultSlot;

	@ModifyConstant(method = "slotsChanged", constant = @Constant(intValue = 6))
	private int pseudoquark$layers(int six) {
		return TweakHooks.bannerLayers();
	}

	/** This version only keeps the limit on the screen, and a banner swapped into the slot gets around that. */
	@Inject(method = "setupResultSlot", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$full(CallbackInfo ci) {
		if (!Features.on("more_banner_layers")) return;
		CompoundTag t = bannerSlot.getItem().getTagElement("BlockEntityTag");
		if (t == null || t.getList("Patterns", 10).size() < TweakHooks.bannerLayers()) return;
		resultSlot.set(ItemStack.EMPTY);
		ci.cancel();
	}
}
