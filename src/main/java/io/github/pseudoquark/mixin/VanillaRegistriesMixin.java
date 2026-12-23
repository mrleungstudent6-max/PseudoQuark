package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.pseudoquark.world.WorldHooks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import org.spongepowered.asm.mixin.Mixin;

/** The game can build its own registries in code (data generation, start-up checks of development runs); our biome is not in those. */
@Mixin(VanillaRegistries.class)
abstract class VanillaRegistriesMixin {
	@WrapMethod(method = "createWorldLookup")
	private static HolderLookup.Provider pseudoquark$withoutOurs(Operation<HolderLookup.Provider> op) {
		WorldHooks.VANILLA_ONLY.set(true);
		try {
			return op.call();
		} finally {
			WorldHooks.VANILLA_ONLY.remove();
		}
	}
}
