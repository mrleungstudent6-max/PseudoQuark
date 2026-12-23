package io.github.pseudoquark.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import io.github.pseudoquark.platform.Hooks;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

/** Fabric API has no event for items clicked onto each other in this version. */
@Mixin(AbstractContainerMenu.class)
abstract class AbstractContainerMenuMixin {
	@Shadow
	protected abstract SlotAccess createCarriedSlotAccess();

	@WrapOperation(method = "doClick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;overrideStackedOnOther(Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/world/inventory/ClickAction;Lnet/minecraft/world/entity/player/Player;)Z"))
	private boolean pseudoquark$click(ItemStack carried, Slot slot, ClickAction action, Player player, Operation<Boolean> op) {
		return Hooks.itemClick(slot.getItem(), slot, carried, createCarriedSlotAccess(), action, player) || op.call(carried, slot, action, player);
	}
}
