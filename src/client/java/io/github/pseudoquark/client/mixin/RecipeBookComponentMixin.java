package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.List;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.recipebook.*;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(RecipeBookComponent.class)
abstract class RecipeBookComponentMixin {
	@Shadow
	@Final
	protected GhostRecipe ghostRecipe;
	@Shadow
	private ClientRecipeBook book;
	@Shadow
	@Final
	private StackedContents stackedContents;
	@Shadow
	protected Minecraft minecraft;
	@Shadow
	protected RecipeBookMenu<?, ?> menu;

	@Unique
	private void pseudoquark$place(RecipeHolder<?> recipe) {
		ghostRecipe.clear();
		minecraft.gameMode.handlePlaceRecipe(minecraft.player.containerMenu.containerId, recipe, false);
	}

	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$makeIngredient(Slot slot, CallbackInfo ci) {
		RecipeHolder<?> recipe = ghostRecipe.getRecipe();
		if (slot == null || slot.hasItem() || slot.index >= menu.getSize() || recipe == null || !Features.on("microcrafting_helper")) return;
		// the first ghost is the result
		for (int i = 1; i < ghostRecipe.size(); i++) if (ghostRecipe.get(i).getX() == slot.x && ghostRecipe.get(i).getY() == slot.y) {
			List<ItemStack> need = List.of(((GhostIngredientAccess) ghostRecipe.get(i)).pseudoquark$ingredient().getItems());
			// the game only keeps the open tab up to date
			for (RecipeCollection c : book.getCollections()) c.canCraft(stackedContents, menu.getGridWidth(), menu.getGridHeight(), book);
			RecipeHolder<?> found = Microcrafting.find(book.getCollections(), need, recipe);
			if (found == null) return;
			Microcrafting.push(recipe, need);
			pseudoquark$place(found);
			ci.cancel();
			return;
		}
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void pseudoquark$resume(CallbackInfo ci) {
		Microcrafting.Step step = Microcrafting.ready();
		if (step != null) pseudoquark$place(step.recipe());
	}
}
