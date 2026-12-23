package io.github.pseudoquark;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.conditions.v1.*;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PseudoQuark implements ModInitializer {
	public static final String ID = "pseudoquark";
	public static final Logger LOG = LoggerFactory.getLogger("PseudoQuark");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	/** Data condition: {"condition": "pseudoquark:feature", "feature": "<id>"}. */
	public record FeatureCondition(String feature) implements ResourceCondition {
		public static final MapCodec<FeatureCondition> CODEC = Codec.STRING.fieldOf("feature").xmap(FeatureCondition::new, FeatureCondition::feature);
		public static final ResourceConditionType<FeatureCondition> TYPE = ResourceConditionType.create(id("feature"), CODEC);

		@Override
		public ResourceConditionType<?> getType() {
			return TYPE;
		}

		@Override
		public boolean test(HolderGetter.Provider registries) {
			return Features.on(feature);
		}
	}

	@Override
	public void onInitialize() {
		ResourceConditions.register(FeatureCondition.TYPE);
		PqAttachments.init();
		io.github.pseudoquark.entity.PqEntities.init();
		Content.init();
		io.github.pseudoquark.item.PqRecipes.init();
	}
}
