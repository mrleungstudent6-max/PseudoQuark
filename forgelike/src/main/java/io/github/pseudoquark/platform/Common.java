package io.github.pseudoquark.platform;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.hooks.TweakHooks;
import io.github.pseudoquark.world.WorldHooks;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;

/** Work that the Forge and NeoForge entry points have in common. */
public final class Common {
	/** Reads nothing from the file; it only gets hold of the placed features while the world's registries load. */
	public static final MapCodec<HolderGetter<PlacedFeature>> PLACED = RecordCodecBuilder.mapCodec(i -> i.group(RegistryOps.<PlacedFeature, HolderGetter<PlacedFeature>>retrieveGetter(Registries.PLACED_FEATURE)).apply(i, g -> g));

	/** The switches of a data condition. */
	public record Switch(String feature, Optional<String> option) {
		public static final MapCodec<Switch> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.fieldOf("feature").forGetter(Switch::feature), Codec.STRING.optionalFieldOf("option").forGetter(Switch::option)).apply(i, Switch::new));

		public boolean on() {
			return io.github.pseudoquark.PseudoQuark.enabled(feature, option);
		}
	}

	private Common() {}

	public static void features(HolderGetter<PlacedFeature> placed, Holder<Biome> biome, BiConsumer<Decoration, Holder<PlacedFeature>> add) {
		for (BiomeRule r : WorldHooks.RULES) if (r.where().test(biome)) placed.get(r.placed()).ifPresent(f -> add.accept(r.step(), f));
	}

	public static void loot(Identifier id, RegistryOps<com.google.gson.JsonElement> registries, LootTable table) {
		if (!id.getNamespace().equals("minecraft")) return;
		LootPoolEntryContainer extra = WorldHooks.extraChoice(id);
		if (extra != null) for (LootPool p : table.pools) {
			List<LootPoolEntryContainer> entries = new ArrayList<>(p.entries);
			entries.add(extra);
			p.entries = entries;
		}
		// not addPool: NeoForge refuses a second pool with the name "main"
		Hooks.extraLoot(id, registries, table.pools::add);
	}

	public interface Defaults {
		<T> void set(Item item, DataComponentType<T> type, T value);
	}

	public static void defaults(Defaults out) {
		TweakHooks.defaults(new TweakHooks.ComponentSetter() {
			@Override
			public <T> void set(Item item, DataComponentType<T> type, T value) {
				out.set(item, type, value);
			}
		});
	}
}
