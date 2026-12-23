package io.github.pseudoquark.item;

import com.google.gson.JsonObject;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Recipes that need code: elytra moulding and runic etching. */
public final class PqRecipes {
	private static final RecipeSerializer<ElytraDuplication> ELYTRA = new SimpleCraftingRecipeSerializer<>((id, category) -> new ElytraDuplication(id));
	private static final RecipeSerializer<DyeFrame> DYE_FRAME = new SimpleCraftingRecipeSerializer<>((id, category) -> new DyeFrame(id));
	private static final RecipeSerializer<RunicEtching> RUNIC = new RecipeSerializer<>() {
		@Override
		public RunicEtching fromJson(ResourceLocation id, JsonObject json) {
			return new RunicEtching(id);
		}

		@Override
		public RunicEtching fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
			return new RunicEtching(id);
		}

		@Override
		public void toNetwork(FriendlyByteBuf buf, RunicEtching recipe) {}
	};

	private PqRecipes() {}

	public static void init() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PseudoQuark.id("elytra_duplication"), ELYTRA);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PseudoQuark.id("runic_etching"), RUNIC);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PseudoQuark.id("dye_item_frame"), DYE_FRAME);
	}

	static class ElytraDuplication extends CustomRecipe {
		private ElytraDuplication(ResourceLocation id) {
			super(id, CraftingBookCategory.EQUIPMENT);
		}

		@Override
		public boolean matches(CraftingContainer in, Level level) {
			int elytra = 0, scale = 0;
			for (int i = 0; i < in.getContainerSize(); i++) {
				ItemStack s = in.getItem(i);
				if (s.is(Items.ELYTRA)) elytra++;
				else if (s.is(Content.item("dragon_scale"))) scale++;
				else if (!s.isEmpty()) return false;
			}
			return elytra == 1 && scale == 1;
		}

		@Override
		public ItemStack assemble(CraftingContainer in, RegistryAccess registries) {
			return new ItemStack(Items.ELYTRA);
		}

		@Override
		public NonNullList<ItemStack> getRemainingItems(CraftingContainer in) {
			NonNullList<ItemStack> out = NonNullList.withSize(in.getContainerSize(), ItemStack.EMPTY);
			for (int i = 0; i < in.getContainerSize(); i++) if (in.getItem(i).is(Items.ELYTRA)) out.set(i, in.getItem(i).copyWithCount(1));
			return out;
		}

		@Override
		public boolean canCraftInDimensions(int w, int h) {
			return w * h >= 2;
		}

		@Override
		public RecipeSerializer<ElytraDuplication> getSerializer() {
			return ELYTRA;
		}
	}

	/** Item frames take dyes the way leather armour does. */
	static class DyeFrame extends CustomRecipe {
		private DyeFrame(ResourceLocation id) {
			super(id, CraftingBookCategory.MISC);
		}

		@Override
		public boolean matches(CraftingContainer in, Level level) {
			int frames = 0, dyes = 0;
			for (ItemStack s : in.getItems()) {
				if (s.is(Items.ITEM_FRAME)) frames++;
				else if (s.getItem() instanceof DyeItem) dyes++;
				else if (!s.isEmpty()) return false;
			}
			return frames == 1 && dyes > 0;
		}

		@Override
		public ItemStack assemble(CraftingContainer in, RegistryAccess registries) {
			ItemStack out = ItemStack.EMPTY;
			List<DyeColor> dyes = new ArrayList<>();
			for (ItemStack s : in.getItems()) {
				if (s.is(Items.ITEM_FRAME)) out = s.copyWithCount(1);
				else if (s.getItem() instanceof DyeItem d) dyes.add(d.getDyeColor());
			}
			if (!out.isEmpty()) ItemData.dye(out, PqItems.dye(ItemData.dyed(out), dyes));
			return out;
		}

		@Override
		public boolean canCraftInDimensions(int w, int h) {
			return w * h >= 2;
		}

		@Override
		public RecipeSerializer<DyeFrame> getSerializer() {
			return DYE_FRAME;
		}
	}

	static class RunicEtching implements SmithingRecipe {
		private final ResourceLocation id;

		private RunicEtching(ResourceLocation id) {
			this.id = id;
		}

		@Override
		public ResourceLocation getId() {
			return id;
		}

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
		public boolean matches(Container in, Level level) {
			if (!in.getItem(0).is(Content.item("runic_template")) || ItemData.enchantments(in.getItem(1)).isEmpty()) return false;
			Integer rune = rune(in.getItem(2));
			return rune != null && !rune.equals(PqItems.RUNE.get(in.getItem(1)));
		}

		@Override
		public ItemStack assemble(Container in, RegistryAccess registries) {
			ItemStack out = in.getItem(1).copyWithCount(1);
			PqItems.RUNE.set(out, Objects.requireNonNull(rune(in.getItem(2))));
			return out;
		}

		@Override
		public boolean isTemplateIngredient(ItemStack s) {
			return s.is(Content.item("runic_template"));
		}

		/** Only used for slot filtering; the enchantment check happens in matches. */
		@Override
		public boolean isBaseIngredient(ItemStack s) {
			return s.getItem().getMaxStackSize() == 1 || s.is(Items.ENCHANTED_BOOK);
		}

		@Override
		public boolean isAdditionIngredient(ItemStack s) {
			return !s.isEmpty() && rune(s) != null;
		}

		@Override
		public ItemStack getResultItem(RegistryAccess registries) {
			return ItemStack.EMPTY;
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
		public RecipeSerializer<RunicEtching> getSerializer() {
			return RUNIC;
		}
	}
}
