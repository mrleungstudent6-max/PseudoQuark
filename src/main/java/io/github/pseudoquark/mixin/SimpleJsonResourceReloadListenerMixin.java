package io.github.pseudoquark.mixin;

import com.google.gson.*;
import io.github.pseudoquark.PseudoQuark;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Data files with a condition: {"condition": "pseudoquark:feature", "feature": "<id>", "option": "<optional switch>"}; Fabric's API only has them from 1.17 on. */
@Mixin(SimpleJsonResourceReloadListener.class)
abstract class SimpleJsonResourceReloadListenerMixin {
	@Inject(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Ljava/util/Map;", at = @At("RETURN"))
	private void pseudoquark$conditions(ResourceManager resources, ProfilerFiller profiler, CallbackInfoReturnable<Map<ResourceLocation, JsonElement>> cir) {
		cir.getReturnValue().entrySet().removeIf(e -> e.getKey().getNamespace().equals(PseudoQuark.ID) && !pseudoquark$applies(e.getValue()));
	}

	private static boolean pseudoquark$applies(JsonElement e) {
		if (!e.isJsonObject() || !e.getAsJsonObject().has("fabric:load_conditions")) return true;
		for (JsonElement c : e.getAsJsonObject().getAsJsonArray("fabric:load_conditions")) {
			JsonObject o = c.getAsJsonObject();
			if (!PseudoQuark.enabled(GsonHelper.getAsString(o, "feature"), Optional.ofNullable(GsonHelper.getAsString(o, "option", null)))) return false;
		}
		return true;
	}
}
