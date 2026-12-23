package io.github.pseudoquark.item;

import com.mojang.serialization.MapCodec;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Recipes that need code: elytra moulding and runic etching. */
public final class PqRecipes {
	private static final RecipeSerializer<ElytraDuplication> ELYTRA = unit(ElytraDuplication.INSTANCE);
	private static final RecipeSerializer<RunicEtching> RUNIC = unit(RunicEtching.INSTANCE);
	private static final RecipeSerializer<DyeFrame> DYE_FRAME = unit(DyeFrame.INSTANCE);

	private PqRecipes() {}

	private static <T extends Recipe<?>> RecipeSerializer<T> unit(T r) {
		MapCodec<T> codec = MapCodec.unit(r);
		StreamCodec<RegistryFriendlyByteBuf, T> stream = StreamCodec.unit(r);
		return new RecipeSerializer<>() {
			@Override
			public MapCodec<T> codec() {
				return codec;
			}

			@Override
			public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
				return stream;
			}
		};
	}

	public static void init() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PseudoQuark.id("elytra_duplication"), ELYTRA);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PseudoQuark.id("runic_etching"), RUNIC);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PseudoQuark.id("dye_item_frame"), DYE_FRAME);
	}

	static class ElytraDuplication extends CustomRecipe {
		static final ElytraDuplication INSTANCE = new ElytraDuplication();

		private ElytraDuplication() {
			super(CraftingBookCategory.EQUIPMENT);
		}

		@Override
		public boolean matches(CraftingInput in, Level level) {
			int elytra = 0, scale = 0;
			for (int i = 0; i < in.size(); i++) {
				ItemStack s = in.getItem(i);
				if (s.is(Items.ELYTRA)) elytra++;
				else if (s.is(Content.item("dragon_scale"))) scale++;
				else if (!s.isEmpty()) return false;
			}
			return elytra == 1 && scale == 1;
		}

		@Override
		public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
			return new ItemStack(Items.ELYTRA);
		}

		@Override
		public NonNullList<ItemStack> getRemainingItems(CraftingInput in) {
			NonNullList<ItemStack> out = NonNullList.withSize(in.size(), ItemStack.EMPTY);
			for (int i = 0; i < in.size(); i++) if (in.getItem(i).is(Items.ELYTRA)) out.set(i, in.getItem(i).copyWithCount(1));
			return out;
		}

		@Override
		public RecipeSerializer<ElytraDuplication> getSerializer() {
			return ELYTRA;
		}
	}

	/** Item frames take dyes the way leather armour does. */
	static class DyeFrame extends CustomRecipe {
		static final DyeFrame INSTANCE = new DyeFrame();

		private DyeFrame() {
			super(CraftingBookCategory.MISC);
		}

		@Override
		public boolean matches(CraftingInput in, Level level) {
			int frames = 0, dyes = 0;
			for (ItemStack s : in.items()) {
				if (s.is(Items.ITEM_FRAME)) frames++;
				else if (s.getItem() instanceof DyeItem) dyes++;
				else if (!s.isEmpty()) return false;
			}
			return frames == 1 && dyes > 0;
		}

		@Override
		public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
			ItemStack out = ItemStack.EMPTY;
			List<DyeColor> dyes = new ArrayList<>();
			for (ItemStack s : in.items()) {
				if (s.is(Items.ITEM_FRAME)) out = s.copyWithCount(1);
				else if (s.getItem() instanceof DyeItem d) dyes.add(d.getDyeColor());
			}
			DyedItemColor old = out.get(DataComponents.DYED_COLOR);
			if (!out.isEmpty()) out.set(DataComponents.DYED_COLOR, new DyedItemColor(PqItems.dye(old == null ? null : old.rgb(), dyes), true));
			return out;
		}

		@Override
		public RecipeSerializer<DyeFrame> getSerializer() {
			return DYE_FRAME;
		}
	}

	static class RunicEtching implements SmithingRecipe {
		static final RunicEtching INSTANCE = new RunicEtching();
		private Ingredient bases;

		/** Rune value for an addition, or null when it is not usable. */
		static Integer rune(ItemStack add) {
			if (add.isEmpty()) return PqItems.NO_GLINT;
			if (add.is(Items.BLAZE_POWDER)) return PqItems.RAINBOW;
			if (add.getItem() instanceof DyeItem dye) return PqItems.dye(null, List.of(dye.getDyeColor()));
			String id = BuiltInRegistries.ITEM.getKey(add.getItem()).getPath();
			Content.Entry e = Content.ENTRIES.get(id);
			return e != null && e.item() == add.getItem() && e.json().get("type").getAsString().equals("cluster") && e.json().has("rgb") ? (Integer) Integer.parseInt(e.json().get("rgb").getAsString(), 16) : null;
		}

		@Override
		public boolean matches(SmithingRecipeInput in, Level level) {
			if (!in.template().is(Content.item("runic_template")) || !(in.base().isEnchanted() || in.base().has(DataComponents.STORED_ENCHANTMENTS))) return false;
			Integer rune = rune(in.addition());
			return rune != null && !rune.equals(in.base().get(PqItems.RUNE));
		}

		@Override
		public ItemStack assemble(SmithingRecipeInput in, HolderLookup.Provider registries) {
			ItemStack out = in.base().copyWithCount(1);
			out.set(PqItems.RUNE, Objects.requireNonNull(rune(in.addition())));
			return out;
		}

		@Override
		public Optional<Ingredient> templateIngredient() {
			return Optional.of(Ingredient.of(Content.item("runic_template")));
		}

		/** Only used for slot filtering; the enchantment check happens in matches. */
		@Override
		public Optional<Ingredient> baseIngredient() {
			if (bases == null) bases = Ingredient.of(BuiltInRegistries.ITEM.stream().filter(i -> i.getDefaultMaxStackSize() == 1 || i == Items.ENCHANTED_BOOK));
			return Optional.of(bases);
		}

		@Override
		public Optional<Ingredient> additionIngredient() {
			return Optional.of(Ingredient.of(BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR && rune(new ItemStack(i)) != null)));
		}

		@Override
		public boolean isSpecial() {
			return true;
		}

		@Override
		public boolean showNotification() {
			return false;
		}

		@Override
		public PlacementInfo placementInfo() {
			return PlacementInfo.NOT_PLACEABLE;
		}

		@Override
		public RecipeSerializer<RunicEtching> getSerializer() {
			return RUNIC;
		}
	}
}
