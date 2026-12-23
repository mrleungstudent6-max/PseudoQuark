package io.github.pseudoquark.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.mixin.RenderTypeAccess;
import io.github.pseudoquark.item.PqItems;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.model.geometry.*;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import org.jspecify.annotations.Nullable;

/** Coloured glints, bucket tints and the recoloured animal textures. */
public final class ItemLooks {
	/** Item model condition: is a feature switched on? */
	public record FeatureProperty(String feature) implements ConditionalItemModelProperty {
		public static final MapCodec<FeatureProperty> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("feature").forGetter(FeatureProperty::feature)).apply(i, FeatureProperty::new));

		@Override
		public boolean get(ItemStack s, @Nullable ClientLevel l, @Nullable LivingEntity e, int seed, ItemDisplayContext c) {
			return Features.on(feature);
		}

		@Override
		public MapCodec<FeatureProperty> type() {
			return CODEC;
		}
	}

	/** Colours of the fish in a bucket. */
	private static final int[] COLORS = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52, 0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};

	public record FishTint(boolean pattern) implements ItemTintSource {
		public static final MapCodec<FishTint> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.BOOL.fieldOf("pattern").forGetter(FishTint::pattern)).apply(i, FishTint::new));

		@Override
		public int calculate(ItemStack s, @Nullable ClientLevel l, @Nullable LivingEntity e) {
			DyeColor c = s.get(pattern ? DataComponents.TROPICAL_FISH_PATTERN_COLOR : DataComponents.TROPICAL_FISH_BASE_COLOR);
			return ARGB.opaque(COLORS[c == null ? pattern ? 0 : 1 : c.getId()]);
		}

		@Override
		public MapCodec<FishTint> type() {
			return CODEC;
		}
	}

	private record Coloured(RenderType base, int rune) {}

	/** Copies of the item render types, one per colour: the quads of an etched item carry them, so the glint pass can tell the colour. */
	private static final Map<Coloured, RenderType> BASES = new HashMap<>();
	private static final Map<RenderType, Integer> RUNES = new IdentityHashMap<>();
	private static final Map<Integer, RenderType> GLINTS = new HashMap<>(), CLEAR_GLINTS = new HashMap<>(), ARMOR = new HashMap<>();
	private static final Set<RenderType> ALL_GLINTS = Collections.newSetFromMap(new IdentityHashMap<>());
	private static final Map<String, Identifier> ANIMALS = new HashMap<>();

	private ItemLooks() {}

	/** Null when the item keeps its normal look. */
	public static Integer rune(ItemStack s) {
		return Features.on("runic_etching") ? s.get(PqItems.RUNE) : null;
	}

	private static Identifier glint(String part, int rune) {
		return PseudoQuark.id("textures/misc/glint_" + part + (rune == PqItems.RAINBOW ? "rainbow" : PqItems.glint(rune).getSerializedName()) + ".png");
	}

	/** The glint to draw over quads of the given render type, or null for vanilla's. */
	public static RenderType glintOver(RenderType base, boolean translucent) {
		Integer rune = RUNES.get(base);
		if (rune == null) return null;
		return (translucent ? CLEAR_GLINTS : GLINTS).computeIfAbsent(rune, r -> {
			RenderSetup.RenderSetupBuilder b = RenderSetup.builder(RenderPipelines.GLINT).withTexture("Sampler0", glint("", r)).setTextureTransform(TextureTransform.GLINT_TEXTURING);
			if (translucent) b.setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET);
			RenderType t = RenderType.create("pseudoquark_glint", b.createRenderSetup());
			ALL_GLINTS.add(t);
			return t;
		});
	}

	/** Glints must be drawn after the items they lie on, so they need buffers of their own. */
	public static boolean ownBuffer(RenderType t) {
		return ALL_GLINTS.contains(t);
	}

	private static RenderType base(RenderType base, int rune) {
		return BASES.computeIfAbsent(new Coloured(base, rune), k -> {
			RenderType t = RenderType.create("pseudoquark_etched_item", ((RenderTypeAccess) base).pseudoquark$state());
			RUNES.put(t, rune);
			return t;
		});
	}

	/** Swaps the render types of the quads in place. */
	public static void recolour(List<BakedQuad> quads, int rune) {
		if (rune == PqItems.NO_GLINT) return;
		quads.replaceAll(q -> {
			BakedQuad.MaterialInfo m = q.materialInfo();
			return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(), q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(), q.direction(),
				new BakedQuad.MaterialInfo(m.sprite(), m.layer(), base(m.itemRenderType(), rune), m.tintIndex(), m.shade(), m.lightEmission()));
		});
	}

	public static RenderType armorGlint(int rune) {
		return ARMOR.computeIfAbsent(rune, r -> RenderType.create("pseudoquark_armor_glint", RenderSetup.builder(RenderPipelines.GLINT).withTexture("Sampler0", glint("armor_", r))
			.setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup()));
	}

	// ------------------------------------------------------------ animals

	/** 0 is the normal look, 1-3 are common ones and 4 is the rare one. */
	public static int animalVariant(UUID id) {
		if (!Features.on("variant_animal_textures")) return 0;
		long h = id.getMostSignificantBits() * 31 ^ id.getLeastSignificantBits();
		h ^= h >>> 29;
		h *= 0x9E3779B97F4A7C15L;
		h ^= h >>> 32;
		if (Long.remainderUnsigned(h, Math.max(1, Features.opt("variant_animal_textures", "rare_chance"))) == 0) return 4;
		return (int) (h >>> 40 & 3);
	}

	/** Recolours whatever texture the current resource packs provide, so no artwork is copied. */
	public static Identifier animalTexture(Identifier base, int variant) {
		if (variant == 0) return base;
		return ANIMALS.computeIfAbsent(base + "#" + variant, k -> {
			Identifier id = PseudoQuark.id("dynamic/" + base.getPath().replace(".png", "") + "_" + variant);
			Minecraft.getInstance().getTextureManager().registerAndLoad(id, new Recoloured(base, variant));
			return id;
		});
	}

	/** Loaded again together with the resource packs. */
	private static class Recoloured extends ReloadableTexture {
		private final Identifier base;
		private final int variant;

		Recoloured(Identifier base, int variant) {
			super(base);
			this.base = base;
			this.variant = variant;
		}

		@Override
		public TextureContents loadContents(ResourceManager resources) throws IOException {
			TextureContents t = TextureContents.load(resources, base);
			NativeImage img = t.image();
			for (int x = 0; x < img.getWidth(); x++) for (int y = 0; y < img.getHeight(); y++) img.setPixel(x, y, paint(img.getPixel(x, y), variant, x, y));
			return t;
		}
	}

	private static int paint(int c, int variant, int x, int y) {
		int a = c >>> 24;
		if (a == 0) return c;
		float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c & 255) / 255F, l = r * 0.3F + g * 0.59F + b * 0.11F;
		switch (variant) {
			case 1 -> { r = r * 0.62F; g = g * 0.55F; b = b * 0.55F; }
			case 2 -> { r = Math.min(1, l * 1.25F + 0.10F); g = Math.min(1, l * 1.08F + 0.07F); b = Math.min(1, l * 0.82F + 0.04F); }
			case 3 -> {
				boolean spot = Math.sin(x * 0.9) + Math.cos(y * 0.8 + x * 0.3) > 0.7;
				float k = spot ? 0.5F : 1.08F;
				r = Math.min(1, r * k); g = Math.min(1, g * k); b = Math.min(1, b * k);
			}
			default -> { r = Math.min(1, l * 0.95F + 0.05F); g = Math.min(1, l * 1.05F + 0.18F); b = Math.min(1, l * 1.15F + 0.28F); }
		}
		return a << 24 | (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255);
	}

	static void init() {
		net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER.put(PseudoQuark.id("feature"), FeatureProperty.CODEC);
		net.minecraft.client.color.item.ItemTintSources.ID_MAPPER.put(PseudoQuark.id("fish"), FishTint.CODEC);
	}
}
