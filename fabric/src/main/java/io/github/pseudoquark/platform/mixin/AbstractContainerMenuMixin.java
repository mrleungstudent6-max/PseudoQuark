package io.github.pseudoquark.platform.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.pseudoquark.platform.Hooks;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;

/** Fabric API has no event for items clicked onto each other in this version. */
@Mixin(AbstractContainerMenu.class)
abstract class AbstractContainerMenuMixin {
	@Shadow
	protected abstract SlotAccess createCarriedSlotAccess();

	@WrapMethod(method = "tryItemClickBehaviourOverride")
	private boolean pseudoquark$click(Player player, ClickAction action, Slot slot, ItemStack clicked, ItemStack carried, Operation<Boolean> op) {
		return Hooks.itemClick(clicked, slot, carried, createCarriedSlotAccess(), action, player) || op.call(player, action, slot, clicked, carried);
	}
}
