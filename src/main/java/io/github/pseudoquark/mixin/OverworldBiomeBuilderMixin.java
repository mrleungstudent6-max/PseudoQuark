package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(OverworldBiomeBuilder.class)
abstract class OverworldBiomeBuilderMixin {
	@Shadow
	@Final
	private Climate.Parameter FULL_RANGE;

	/** Deep below the middle of the continents, where it takes over part of the space of the vanilla cave biomes. The game first asks before any mod has registered a biome. */
	@Inject(method = "addUndergroundBiomes", at = @At("RETURN"))
	private void pseudoquark$weald(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> biomes, CallbackInfo ci) {
		if (!Features.on("glimmering_weald") || !BuiltinRegistries.BIOME.containsKey(io.github.pseudoquark.world.WorldHooks.WEALD)) return;
		biomes.accept(Pair.of(Climate.parameters(FULL_RANGE, Climate.Parameter.span(-1, -0.1F), Climate.Parameter.span(0.03F, 0.6F), Climate.Parameter.span(-0.375F, 0.05F), Climate.Parameter.span(0.6F, 1), Climate.Parameter.span(0.1F, 0.7F), 0), io.github.pseudoquark.world.WorldHooks.WEALD));
	}
}
