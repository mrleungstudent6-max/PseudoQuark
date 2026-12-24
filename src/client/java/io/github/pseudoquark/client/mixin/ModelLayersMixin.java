package io.github.pseudoquark.client.mixin;

import net.minecraft.client.model.geom.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModelLayers.class)
abstract class ModelLayersMixin {
	/** As with the texture: the namespace of our woods must not end up in the middle of the path. */
	@Inject(method = "createSignModelName", at = @At("HEAD"), cancellable = true)
	private static void pseudoquark$ours(WoodType wood, CallbackInfoReturnable<ModelLayerLocation> cir) {
		if (!wood.name().contains(":")) return;
		ResourceLocation id = new ResourceLocation(wood.name());
		cir.setReturnValue(new ModelLayerLocation(new ResourceLocation(id.getNamespace(), "sign/" + id.getPath()), "main"));
	}
}
