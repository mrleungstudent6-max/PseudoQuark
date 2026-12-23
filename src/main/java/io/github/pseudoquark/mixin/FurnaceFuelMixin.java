package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.hooks.TweakHooks;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceFuelMixin {
	@ModifyReturnValue(method = "getFuel", at = @At("RETURN"))
	private static Map<Item, Integer> pseudoquark$ours(Map<Item, Integer> fuels) {
		TweakHooks.fuels(fuels::put);
		return fuels;
	}
}
