package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.*;
import io.github.pseudoquark.PseudoQuark;
import net.minecraft.resources.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** This version calls every world with biomes or features from a data file experimental and warns each time it is opened. Ours are here to stay. */
@Mixin(RegistryLoader.class)
abstract class RegistryLoaderMixin {
	@ModifyExpressionValue(method = "overrideElementFromResources(Lnet/minecraft/core/WritableRegistry;Lnet/minecraft/resources/ResourceKey;Lcom/mojang/serialization/Codec;Lnet/minecraft/resources/ResourceKey;Ljava/util/Optional;Lcom/mojang/serialization/DynamicOps;)Lcom/mojang/serialization/DataResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/RegistryResourceAccess$EntryThunk;parseElement(Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Decoder;)Lcom/mojang/serialization/DataResult;"))
	private DataResult<?> pseudoquark$stable(DataResult<?> parsed, @Local(argsOnly = true, ordinal = 1) ResourceKey<?> key) {
		ResourceLocation id = key.location();
		return id.getNamespace().equals(PseudoQuark.ID) || id.toString().equals("minecraft:azalea_tree") ? parsed.setLifecycle(Lifecycle.stable()) : parsed;
	}
}
