package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.hooks.Recipes;
import java.util.Optional;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin {
	@ModifyReturnValue(method = {"getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;", "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;"}, at = @At("RETURN"))
	private Optional<?> pseudoquark$specific(Optional<?> found, @Local(argsOnly = true) RecipeInput in, @Local(argsOnly = true) Level level) {
		return in instanceof CraftingInput c ? Recipes.specific(found, ((RecipeManager) (Object) this).getRecipes(), c, level) : found;
	}
}
