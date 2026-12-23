package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.*;
import io.github.pseudoquark.PseudoQuark;
import net.minecraft.resources.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** This version calls every world with features from a data file experimental and warns each time it is opened. Ours are here to stay. */
@Mixin(RegistryReadOps.class)
abstract class RegistryReadOpsMixin {
	@ModifyExpressionValue(method = "readAndRegisterElement", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/RegistryReadOps$ResourceAccess;parseElement(Lcom/mojang/serialization/DynamicOps;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;Lcom/mojang/serialization/Decoder;)Lcom/mojang/serialization/DataResult;"))
	private DataResult<?> pseudoquark$stable(DataResult<?> parsed, @Local(argsOnly = true) ResourceLocation id) {
		return id.getNamespace().equals(PseudoQuark.ID) ? parsed.setLifecycle(Lifecycle.stable()) : parsed;
	}
}
