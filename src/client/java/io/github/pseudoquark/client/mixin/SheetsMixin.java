package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.PseudoQuark;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Sheets.class)
abstract class SheetsMixin {
	@ModifyReturnValue(method = "chooseMaterial(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/level/block/state/properties/ChestType;Z)Lnet/minecraft/client/resources/model/Material;", at = @At("RETURN"))
	private static Material pseudoquark$sprite(Material vanilla, @Local(argsOnly = true) BlockEntity be, @Local(argsOnly = true) ChestType type) {
		ResourceLocation id = BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock());
		return !id.getNamespace().equals(PseudoQuark.ID) ? vanilla : new Material(Sheets.CHEST_SHEET, PseudoQuark.id("entity/chest/" + id.getPath() + (type == ChestType.LEFT ? "_left" : type == ChestType.RIGHT ? "_right" : "")));
	}
}
