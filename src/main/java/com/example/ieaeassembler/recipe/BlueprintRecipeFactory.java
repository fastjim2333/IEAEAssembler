package com.example.ieaeassembler.recipe;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Converts an IE 0.12 blueprint recipe into the immutable pattern snapshot. */
public final class BlueprintRecipeFactory {
    private BlueprintRecipeFactory() {
    }

    public static BlueprintRecipeSnapshot snapshot(BlueprintCraftingRecipe recipe) {
        List<ItemStack> inputs = new ArrayList<ItemStack>();
        for (IngredientStack ingredient : getPatternIngredients(recipe)) {
            ItemStack example = RecipeMaterials.example(ingredient);
            int count = getPatternInputCount(ingredient);
            if (example.isEmpty() || count <= 0 || count > example.getMaxStackSize()) {
                inputs.clear();
                break;
            }
            example.setCount(count);
            inputs.add(example);
        }

        List<ItemStack> outputs = copyStacks(recipe.getItemOutputs());
        List<ItemStack> containers = new ArrayList<ItemStack>();
        List<IngredientStack> ingredients = recipe.getFormattedInputs();
        if (inputs.size() == ingredients.size()) {
            for (int i = 0; i < ingredients.size(); i++) {
                try {
                    containers.addAll(RecipeMaterials.remainders(ingredients.get(i), inputs.get(i)));
                } catch (IllegalArgumentException unsupportedContainer) {
                    inputs.clear();
                    containers.clear();
                    break;
                }
            }
        }
        ItemStack blueprint = BlueprintCraftingRecipe.getTypedBlueprint(recipe.blueprintCategory);
        String blueprintKey = stackKey(blueprint);
        String sourceMod = sourceMod(outputs, blueprint);
        String canonical = canonical(recipe, blueprintKey, inputs, outputs);
        String hash = RecipeKey.sha256(canonical);
        String displayName = outputs.isEmpty() ? recipe.blueprintCategory : outputs.get(0).getDisplayName();
        return new BlueprintRecipeSnapshot(
                hash,
                blueprintKey,
                sourceMod,
                displayName,
                inputs,
                outputs,
                containers,
                Collections.<ItemStack>emptyList(),
                Collections.<ItemStack>emptyList(),
                recipe.getTotalProcessTime(),
                Math.max(1, recipe.getTotalProcessEnergy() / Math.max(1, recipe.getTotalProcessTime())),
                hash);
    }

    public static boolean isSupported(BlueprintCraftingRecipe recipe, BlueprintRecipeSnapshot snapshot) {
        if (snapshot.getInputs().isEmpty() || snapshot.getInputs().size() > 9
                || snapshot.getInputs().size() != recipe.getFormattedInputs().size()
                || snapshot.getOutputs().isEmpty() || recipe.output.isEmpty()
                || !ItemStack.areItemStacksEqual(recipe.output, snapshot.getOutputs().get(0))
                || (recipe.getFluidOutputs() != null && !recipe.getFluidOutputs().isEmpty())) {
            return false;
        }
        for (ItemStack input : snapshot.getInputs()) {
            if (input.getCount() > input.getMaxStackSize()) {
                return false;
            }
        }
        List<ItemStack> material = new ArrayList<ItemStack>(snapshot.getInputs());
        material.addAll(snapshot.getOutputs());
        material.addAll(snapshot.getContainerReturns());
        int slots = 0;
        for (ItemStack stack : snapshot.getOutputs()) {
            if (stack.getMaxStackSize() <= 0) return false;
            slots += (stack.getCount() + stack.getMaxStackSize() - 1) / stack.getMaxStackSize();
        }
        for (ItemStack stack : snapshot.getContainerReturns()) {
            if (stack.getMaxStackSize() <= 0) return false;
            slots += (stack.getCount() + stack.getMaxStackSize() - 1) / stack.getMaxStackSize();
        }
        if (slots > 18) {
            return false;
        }
        // IE merges outputs using item and metadata, so reject NBT variants that
        // its native routing would combine and damage.
        for (int i = 0; i < material.size(); i++) {
            for (int j = i + 1; j < material.size(); j++) {
                ItemStack a = material.get(i);
                ItemStack b = material.get(j);
                if (a.getItem() == b.getItem() && a.getMetadata() == b.getMetadata()
                        && !ItemStack.areItemStackTagsEqual(a, b)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static List<IngredientStack> getPatternIngredients(BlueprintCraftingRecipe recipe) {
        List<IngredientStack> result = new ArrayList<IngredientStack>();
        for (IngredientStack ingredient : recipe.getFormattedInputs()) {
            List<ItemStack> choices = ingredient.getSizedStackList();
            if (choices != null && !choices.isEmpty() && !choices.get(0).isEmpty()) {
                result.add(ingredient);
            } else if (!ingredient.getExampleStack().isEmpty()) {
                result.add(ingredient);
            }
        }
        return result;
    }

    public static int getPatternInputCount(IngredientStack ingredient) {
        return RecipeMaterials.inputCount(ingredient);
    }

    public static BlueprintCraftingRecipe findRecipe(String recipeKey) {
        if (recipeKey == null || recipeKey.isEmpty()) {
            return null;
        }
        for (String category : BlueprintCraftingRecipe.recipeList.keySet()) {
            for (BlueprintCraftingRecipe recipe : BlueprintCraftingRecipe.recipeList.get(category)) {
                if (recipeKey.equals(snapshot(recipe).getRecipeKey())) {
                    return recipe;
                }
            }
        }
        return null;
    }

    private static String canonical(BlueprintCraftingRecipe recipe, String blueprintKey,
                                    List<ItemStack> inputs, List<ItemStack> outputs) {
        StringBuilder value = new StringBuilder(recipe.blueprintCategory).append('|').append(blueprintKey);
        value.append('|').append(recipe.getTotalProcessTime());
        value.append('|').append(recipe.getTotalProcessEnergy());
        for (ItemStack stack : inputs) {
            value.append('|').append(stackKey(stack));
        }
        value.append("->");
        for (ItemStack stack : outputs) {
            value.append('|').append(stackKey(stack));
        }
        for (IngredientStack ingredient : recipe.getFormattedInputs()) {
            value.append("|ingredient:").append(ingredient.writeToNBT(new NBTTagCompound()));
        }
        return value.toString();
    }

    private static String sourceMod(List<ItemStack> outputs, ItemStack blueprint) {
        ItemStack source = !outputs.isEmpty() ? outputs.get(0) : blueprint;
        if (source.isEmpty()) {
            return "unknown";
        }
        ResourceLocation name = Item.REGISTRY.getNameForObject(source.getItem());
        return name == null ? "unknown" : name.getResourceDomain();
    }

    public static String stackKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "empty";
        }
        ResourceLocation name = Item.REGISTRY.getNameForObject(stack.getItem());
        return (name == null ? "unknown" : name.toString()) + ':' + stack.getMetadata()
                + ':' + stack.getCount() + ':' + (stack.hasTagCompound() ? stack.getTagCompound() : "");
    }

    private static List<ItemStack> copyStacks(Iterable<ItemStack> stacks) {
        List<ItemStack> result = new ArrayList<ItemStack>();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                result.add(stack.copy());
            }
        }
        return result;
    }
}
