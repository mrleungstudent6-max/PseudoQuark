package io.github.pseudoquark.mixin;

import io.github.pseudoquark.hooks.TweakHooks;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceFuelMixin {
	/** The finished table, right before it is remembered. */
	@ModifyVariable(method = "getFuel", ordinal = 1, at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTSTATIC, target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;fuelCache:Ljava/util/Map;"))
	private static Map<Item, Integer> pseudoquark$ours(Map<Item, Integer> fuels) {
		TweakHooks.fuels(fuels::put);
		return fuels;
	}
}
