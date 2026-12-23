package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.List;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.recipebook.*;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(RecipeBookComponent.class)
abstract class RecipeBookComponentMixin {
	@Shadow
	@Final
	private GhostSlots ghostSlots;
	@Shadow
	private ClientRecipeBook book;
	@Shadow
	private RecipeCollection lastRecipeCollection;
	@Shadow
	private RecipeDisplayId lastRecipe;

	@Shadow
	private void tryPlaceRecipe(RecipeCollection collection, RecipeDisplayId recipe, boolean useMaxItems) {}

	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void pseudoquark$makeIngredient(SlotWidget widget, CallbackInfo ci) {
		if (widget == null || widget.slot().hasItem() || lastRecipe == null || lastRecipeCollection == null || !Features.on("microcrafting_helper")) return;
		if (!(((GhostSlotsAccess) ghostSlots).pseudoquark$ingredients().get(widget.slot()) instanceof GhostSlotAccess ghost) || ghost.pseudoquark$result()) return;
		Microcrafting.Found found = Microcrafting.find(book.getCollections(), ghost.pseudoquark$items(), lastRecipe);
		if (found == null) return;
		Microcrafting.push(lastRecipeCollection, lastRecipe, ghost.pseudoquark$items());
		tryPlaceRecipe(found.collection(), found.recipe(), false);
		ci.cancel();
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void pseudoquark$resume(CallbackInfo ci) {
		Microcrafting.Step step = Microcrafting.ready();
		if (step != null) tryPlaceRecipe(step.collection(), step.recipe(), false);
	}
}
