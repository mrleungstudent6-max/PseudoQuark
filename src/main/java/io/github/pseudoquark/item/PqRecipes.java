package io.github.pseudoquark.item;

import com.google.gson.JsonObject;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Recipes that need code: elytra moulding and runic etching. */
public final class PqRecipes {
	private static final RecipeSerializer<ElytraDuplication> ELYTRA = new SimpleRecipeSerializer<>(ElytraDuplication::new);
	private static final RecipeSerializer<DyeFrame> DYE_FRAME = new SimpleRecipeSerializer<>(DyeFrame::new);
	private static final RecipeSerializer<RunicEtching> RUNIC = new SimpleRecipeSerializer<>(RunicEtching::new);
	private static final RecipeSerializer<TintTemplate> TINT = new SimpleRecipeSerializer<>(TintTemplate::new);

	private PqRecipes() {}

	public static void init() {
		Registry.register(Registry.RECIPE_SERIALIZER, PseudoQuark.id("elytra_duplication"), ELYTRA);
		Registry.register(Registry.RECIPE_SERIALIZER, PseudoQuark.id("runic_etching"), RUNIC);
		Registry.register(Registry.RECIPE_SERIALIZER, PseudoQuark.id("tint_runic_template"), TINT);
		Registry.register(Registry.RECIPE_SERIALIZER, PseudoQuark.id("dye_item_frame"), DYE_FRAME);
	}

	static class ElytraDuplication extends CustomRecipe {
		private ElytraDuplication(ResourceLocation id) {
			super(id);
		}

		@Override
		public boolean matches(CraftingContainer in, Level level) {
			int elytra = 0, scale = 0;
			for (int i = 0; i < in.getContainerSize(); i++) {
				ItemStack s = in.getItem(i);
				if (s.getItem() == Items.ELYTRA) elytra++;
				else if (s.getItem() == Content.item("dragon_scale")) scale++;
				else if (!s.isEmpty()) return false;
			}
			return elytra == 1 && scale == 1;
		}

		@Override
		public ItemStack assemble(CraftingContainer in) {
			return new ItemStack(Items.ELYTRA);
		}

		@Override
		public NonNullList<ItemStack> getRemainingItems(CraftingContainer in) {
			NonNullList<ItemStack> out = NonNullList.withSize(in.getContainerSize(), ItemStack.EMPTY);
			for (int i = 0; i < in.getContainerSize(); i++) if (in.getItem(i).getItem() == Items.ELYTRA) out.set(i, ItemData.copy(in.getItem(i), 1));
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
			super(id);
		}

		@Override
		public boolean matches(CraftingContainer in, Level level) {
			int frames = 0, dyes = 0;
			for (int i = 0; i < in.getContainerSize(); i++) {
				ItemStack s = in.getItem(i);
				if (s.getItem() == Items.ITEM_FRAME) frames++;
				else if (s.getItem() instanceof DyeItem) dyes++;
				else if (!s.isEmpty()) return false;
			}
			return frames == 1 && dyes > 0;
		}

		@Override
		public ItemStack assemble(CraftingContainer in) {
			ItemStack out = ItemStack.EMPTY;
			List<DyeColor> dyes = new ArrayList<>();
			for (int i = 0; i < in.getContainerSize(); i++) {
				ItemStack s = in.getItem(i);
				if (s.getItem() == Items.ITEM_FRAME) out = ItemData.copy(s, 1);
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

	/** Rune value for an addition, or null when it is not usable. */
	static Integer rune(ItemStack add) {
		if (add.getItem() == Items.BLAZE_POWDER) return PqItems.RAINBOW;
		if (add.getItem() instanceof DyeItem dye) return PqItems.dye(null, Java8.list(dye.getDyeColor()));
		String id = Registry.ITEM.getKey(add.getItem()).getPath();
		Content.Entry e = Content.ENTRIES.get(id);
		return e != null && e.item() == add.getItem() && e.json().get("type").getAsString().equals("cluster") && e.json().has("rgb") ? (Integer) Integer.parseInt(e.json().get("rgb").getAsString(), 16) : null;
	}

	/** A smithing table has two slots in this version, so the template carries the colour. */
	static class TintTemplate extends CustomRecipe {
		private TintTemplate(ResourceLocation id) {
			super(id);
		}

		@Override
		public boolean matches(CraftingContainer in, Level level) {
			return !assemble(in).isEmpty();
		}

		@Override
		public ItemStack assemble(CraftingContainer in) {
			ItemStack template = null;
			Integer rune = null;
			for (int i = 0; i < in.getContainerSize(); i++) {
				ItemStack s = in.getItem(i);
				if (s.isEmpty()) continue;
				Integer r = rune(s);
				if (r != null && rune == null) rune = r;
				else if (r == null && template == null && s.getItem() == Content.item("runic_template")) template = s;
				else return ItemStack.EMPTY;
			}
			if (template == null || rune == null) return ItemStack.EMPTY;
			ItemStack out = ItemData.copy(template, 1);
			PqItems.RUNE.set(out, rune);
			return out;
		}

		@Override
		public boolean canCraftInDimensions(int w, int h) {
			return w * h >= 2;
		}

		@Override
		public RecipeSerializer<TintTemplate> getSerializer() {
			return TINT;
		}
	}

	/** An enchanted item and a template; one without a colour hides the glint. */
	static class RunicEtching extends UpgradeRecipe {
		private RunicEtching(ResourceLocation id) {
			super(id, Ingredient.EMPTY, Ingredient.EMPTY, ItemStack.EMPTY);
		}

		private static Integer target(ItemStack template) {
			Integer rune = PqItems.RUNE.get(template);
			return rune == null ? (Integer) PqItems.NO_GLINT : rune;
		}

		@Override
		public boolean matches(Container in, Level level) {
			return isAdditionIngredient(in.getItem(1)) && !ItemData.enchantments(in.getItem(0)).isEmpty() && !target(in.getItem(1)).equals(PqItems.RUNE.get(in.getItem(0)));
		}

		@Override
		public ItemStack assemble(Container in) {
			ItemStack out = ItemData.copy(in.getItem(0), 1);
			PqItems.RUNE.set(out, target(in.getItem(1)));
			return out;
		}

		@Override
		public boolean isAdditionIngredient(ItemStack s) {
			return s.getItem() == Content.item("runic_template");
		}

		@Override
		public boolean isSpecial() {
			return true;
		}

		@Override
		public RecipeSerializer<RunicEtching> getSerializer() {
			return RUNIC;
		}
	}
}
