package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.player.*;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Shadow
	@Final
	private DataSlot cost;
	@Unique
	private boolean pseudoquark$cosmetic;

	private AnvilMenuMixin(MenuType<?> type, int id, Inventory inv, ContainerLevelAccess access) {
		super(type, id, inv, access);
	}

	/** Whatever comes out without a second item has merely been renamed. The slots are empty by the time of the wear step. */
	@Inject(method = "onTake", at = @At("HEAD"))
	private void pseudoquark$remember(Player player, ItemStack carried, CallbackInfoReturnable<ItemStack> cir) {
		pseudoquark$cosmetic = inputSlots.getItem(1).isEmpty() && Features.on("cosmetic_anvil");
	}

	/** Takes the place of the whole wear step, leaving only the sound of its harmless outcome. */
	@WrapOperation(method = "onTake", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"))
	private void pseudoquark$noWear(ContainerLevelAccess where, BiConsumer<Level, BlockPos> wear, Operation<Void> op) {
		op.call(where, pseudoquark$cosmetic ? (BiConsumer<Level, BlockPos>) (l, pos) -> l.levelEvent(1030, pos, 0) : wear);
	}

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$tome(CallbackInfo ci) {
		ItemStack out = ToolHooks.applyTome(inputSlots.getItem(0), inputSlots.getItem(1));
		if (out.isEmpty()) return;
		repairItemCountCost = 0;
		cost.set(Features.opt("ancient_tomes", "xp_cost"));
		resultSlots.setItem(0, out);
		broadcastChanges();
		ci.cancel();
	}

	@Shadow
	private int repairItemCountCost;
}
