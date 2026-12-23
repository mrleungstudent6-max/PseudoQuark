package io.github.pseudoquark.fabric.mixin;

import io.github.pseudoquark.item.PqItems;
import io.github.pseudoquark.platform.Hooks;
import java.util.List;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Items do not hear about being clicked onto each other in this version. */
@Mixin(AbstractContainerMenu.class)
abstract class AbstractContainerMenuMixin {
	@Shadow
	@Final
	public List<Slot> slots;
	@Shadow
	private int quickcraftStatus;

	@Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$click(int index, int button, ClickType type, Player player, CallbackInfoReturnable<ItemStack> cir) {
		if (type != ClickType.PICKUP || button != 0 && button != 1 || index < 0 || index >= slots.size() || quickcraftStatus != 0) return;
		Slot slot = slots.get(index);
		Inventory inv = player.inventory;
		ItemStack carried = inv.getCarried(), there = slot.getItem(), before = there.copy();
		boolean secondary = button == 1;
		if (!Hooks.itemClick(there, slot, carried, inv::setCarried, secondary, player)
			&& !(carried.getItem() instanceof PqItems.Clickable && ((PqItems.Clickable) carried.getItem()).overrideStackedOnOther(carried, slot, secondary, player))
			&& !(there.getItem() instanceof PqItems.Clickable && ((PqItems.Clickable) there.getItem()).overrideOtherStackedOnMe(there, carried, slot, secondary, player, inv::setCarried))) return;
		slot.setChanged();
		cir.setReturnValue(before);
	}
}
