package io.github.pseudoquark.forge.mixin;

import io.github.pseudoquark.platform.ForgeMain;
import java.util.concurrent.*;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Forge's loot event does not say which registries the table is loaded with. */
@Mixin(ResourceManagerRegistryLoadTask.class)
abstract class RegistryLoadMixin<T> extends RegistryLoadTask<T> {
	private RegistryLoadMixin() {
		super(null, null, null);
	}

	@Inject(method = "load", at = @At("HEAD"))
	private void pseudoquark$remember(HolderGetter.Provider context, Executor executor, CallbackInfoReturnable<CompletableFuture<?>> cir) {
		if ((Object) registryKey() == Registries.LOOT_TABLE) ForgeMain.lootRegistries = context;
	}
}
