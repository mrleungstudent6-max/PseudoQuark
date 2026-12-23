package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Shadow
	private boolean onlyRenaming;
	@Shadow
	@Final
	private DataSlot cost;
	@Unique
	private static final ThreadLocal<Boolean> pseudoquark$cosmetic = ThreadLocal.withInitial(() -> false);

	private AnvilMenuMixin(MenuType<?> type, int id, Inventory inv, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slots) {
		super(type, id, inv, access, slots);
	}

	@Inject(method = "onTake", at = @At("HEAD"))
	private void pseudoquark$remember(Player player, ItemStack carried, CallbackInfo ci) {
		pseudoquark$cosmetic.set(onlyRenaming && Features.on("cosmetic_anvil"));
	}

	@ModifyExpressionValue(method = "lambda$onTake$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F"))
	private static float pseudoquark$noWear(float original) {
		return pseudoquark$cosmetic.get() ? 1 : original;
	}

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$tome(CallbackInfo ci) {
		ItemStack out = ToolHooks.applyTome(inputSlots.getItem(0), inputSlots.getItem(1));
		if (out.isEmpty()) return;
		onlyRenaming = false;
		repairItemCountCost = 0;
		cost.set(Features.opt("ancient_tomes", "xp_cost"));
		resultSlots.setItem(0, out);
		broadcastChanges();
		ci.cancel();
	}

	@Shadow
	private int repairItemCountCost;
}
