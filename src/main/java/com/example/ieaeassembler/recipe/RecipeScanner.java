package com.example.ieaeassembler.recipe;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Entry point for the dynamic IE blueprint registry scan. */
public final class RecipeScanner {
    public List<BlueprintCraftingRecipe> scanRawRecipes() {
        List<BlueprintCraftingRecipe> recipes = new ArrayList<BlueprintCraftingRecipe>();
        for (String category : BlueprintCraftingRecipe.recipeList.keySet()) {
            recipes.addAll(BlueprintCraftingRecipe.recipeList.get(category));
        }
        return Collections.unmodifiableList(recipes);
    }
}
