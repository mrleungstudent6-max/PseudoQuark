package io.github.pseudoquark.client.mixin;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Sheets.class)
abstract class SheetsMixin {
	/** The names of our woods carry a namespace, which the game would put into the middle of the path. */
	@Inject(method = "createSignMaterial", at = @At("HEAD"), cancellable = true)
	private static void pseudoquark$ours(WoodType wood, CallbackInfoReturnable<Material> cir) {
		if (!wood.name().contains(":")) return;
		ResourceLocation id = new ResourceLocation(wood.name());
		cir.setReturnValue(new Material(Sheets.SIGN_SHEET, new ResourceLocation(id.getNamespace(), "entity/signs/" + id.getPath())));
	}
}
