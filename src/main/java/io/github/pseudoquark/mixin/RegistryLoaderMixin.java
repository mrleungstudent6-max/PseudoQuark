package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.*;
import io.github.pseudoquark.PseudoQuark;
import java.util.Optional;
import net.minecraft.resources.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** This version calls every world with biomes or features from a data file experimental and warns each time it is opened. Ours are here to stay. */
@Mixin(RegistryLoader.class)
abstract class RegistryLoaderMixin {
	@ModifyExpressionValue(method = "overrideElementFromResources", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/RegistryResourceAccess;parseElement(Lcom/mojang/serialization/DynamicOps;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;Lcom/mojang/serialization/Decoder;)Ljava/util/Optional;"))
	private Optional<DataResult<?>> pseudoquark$stable(Optional<DataResult<?>> parsed, @Local(argsOnly = true, ordinal = 1) ResourceKey<?> key) {
		ResourceLocation id = key.location();
		if (id.getNamespace().equals(PseudoQuark.ID) || id.toString().equals("minecraft:azalea_tree")) return parsed.map(r -> r.setLifecycle(Lifecycle.stable()));
		return parsed;
	}
}
