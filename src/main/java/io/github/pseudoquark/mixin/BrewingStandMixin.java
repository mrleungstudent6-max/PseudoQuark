package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BrewingStandBlockEntity.class)
abstract class BrewingStandMixin {
	@WrapOperation(method = "doBrew", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;getCraftingRemainder()Lnet/minecraft/world/item/ItemStackTemplate;"))
	private static ItemStackTemplate pseudoquark$breath(Item item, Operation<ItemStackTemplate> op) {
		return item == Items.DRAGON_BREATH && Features.on("utility_recipes") && Features.opt("utility_recipes", "breath_consumes_bottle") != 0 ? null : op.call(item);
	}
}
