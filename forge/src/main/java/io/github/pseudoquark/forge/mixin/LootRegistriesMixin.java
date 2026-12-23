package io.github.pseudoquark.forge.mixin;

import com.google.gson.JsonElement;
import io.github.pseudoquark.platform.ForgeMain;
import java.util.concurrent.*;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's loot event does not say which registries the table is loaded with. */
@Mixin(ReloadableServerRegistries.class)
abstract class LootRegistriesMixin {
	@Inject(method = "scheduleRegistryLoad", at = @At("HEAD"))
	private static void pseudoquark$remember(LootDataType<?> type, RegistryOps<JsonElement> ops, ResourceManager manager, Executor executor, CallbackInfoReturnable<CompletableFuture<?>> cir) {
		ForgeMain.lootRegistries = ops;
	}
}
