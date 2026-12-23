package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChestRenderer.class)
abstract class ChestRendererMixin {
	@ModifyExpressionValue(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Sheets;chooseMaterial(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/level/block/state/properties/ChestType;Z)Lnet/minecraft/client/resources/model/Material;"))
	private Material pseudoquark$sprite(Material vanilla, @Local(argsOnly = true) BlockEntity be, @Local ChestType type) {
		// the chest drawn for vanilla's items stands nowhere
		if (!be.hasLevel() && be.blockState == null) return vanilla;
		ResourceLocation id = Registry.BLOCK.getKey(be.getBlockState().getBlock());
		return !id.getNamespace().equals(PseudoQuark.ID) ? vanilla : new Material(Sheets.CHEST_SHEET, PseudoQuark.id("entity/chest/" + id.getPath() + (type == ChestType.LEFT ? "_left" : type == ChestType.RIGHT ? "_right" : "")));
	}
}
