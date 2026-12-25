package com.example.ieaeassembler.pattern;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import com.example.ieaeassembler.recipe.BlueprintRecipeFactory;
import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.storage.data.IAEItemStack;
import appeng.util.item.AEItemStack;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** AE2 rv6 pattern adapter. Recipe snapshot decoding is filled by PatternCodec. */
public final class IEPatternDetails implements ICraftingPatternDetails {
    private final ItemStack pattern;
    private final BlueprintRecipeSnapshot snapshot;

    public IEPatternDetails(ItemStack pattern) {
        this.pattern = pattern.copy();
        this.pattern.setCount(1);
        this.snapshot = PatternCodec.readSnapshot(pattern);
    }

    @Override
    public ItemStack getPattern() {
        return pattern.copy();
    }

    @Override
    public boolean isValidItemForSlot(int slot, ItemStack stack, World world) {
        if (snapshot == null || slot < 0 || slot >= snapshot.getInputs().size() || stack.isEmpty()) {
            return false;
        }
        BlueprintCraftingRecipe recipe = BlueprintRecipeFactory.findRecipe(snapshot.getRecipeKey());
        List<IngredientStack> ingredients = recipe == null ? null : BlueprintRecipeFactory.getPatternIngredients(recipe);
        if (ingredients == null || slot >= ingredients.size()) {
            return false;
        }
        IngredientStack ingredient = ingredients.get(slot);
        return stack.getCount() >= snapshot.getInputs().get(slot).getCount()
                && ingredient.matchesItemStackIgnoringSize(stack);
    }

    @Override
    public boolean isCraftable() {
        return true;
    }

    @Override
    public IAEItemStack[] getInputs() {
        if (snapshot == null) {
            return new IAEItemStack[0];
        }
        List<ItemStack> inputs = new ArrayList<ItemStack>();
        addCopies(inputs, snapshot.getInputs());
        return toAEStacks(inputs);
    }

    @Override
    public IAEItemStack[] getCondensedInputs() {
        return condense(getInputs());
    }

    @Override
    public IAEItemStack[] getCondensedOutputs() {
        return condense(getOutputs());
    }

    @Override
    public IAEItemStack[] getOutputs() {
        IAEItemStack[] outputs = toAEStacks(allOutputs());
        for (IAEItemStack output : outputs) {
            output.setCraftable(true);
        }
        return outputs;
    }

    @Override
    public boolean canSubstitute() {
        return false;
    }

    private static IAEItemStack[] condense(IAEItemStack[] stacks) {
        List<IAEItemStack> result = new ArrayList<IAEItemStack>();
        for (IAEItemStack stack : stacks) {
            IAEItemStack match = null;
            for (IAEItemStack existing : result) {
                if (existing.isSameType(stack)) {
                    match = existing;
                    break;
                }
            }
            if (match == null) {
                result.add(stack.copy());
            } else {
                match.setStackSize(match.getStackSize() + stack.getStackSize());
            }
        }
        return result.toArray(new IAEItemStack[result.size()]);
    }

    @Override
    public ItemStack getOutput(InventoryCrafting crafting, World world) {
        List<ItemStack> outputs = allOutputs();
        if (outputs == null || outputs.isEmpty()) return ItemStack.EMPTY;
        return outputs.get(0).copy();
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public void setPriority(int priority) {
        // Priority is owned by the pattern provider, not by the encoded recipe.
    }

    static IAEItemStack toAEStack(ItemStack stack) {
        return stack.isEmpty() ? null : AEItemStack.fromItemStack(stack);
    }

    private static IAEItemStack[] toAEStacks(List<ItemStack> stacks) {
        if (stacks == null || stacks.isEmpty()) {
            return new IAEItemStack[0];
        }
        List<IAEItemStack> result = new ArrayList<IAEItemStack>(stacks.size());
        for (ItemStack stack : stacks) {
            IAEItemStack converted = toAEStack(stack);
            if (converted != null) {
                result.add(converted);
            }
        }
        return result.toArray(new IAEItemStack[result.size()]);
    }

    private List<ItemStack> allOutputs() {
        if (snapshot == null) {
            return null;
        }
        List<ItemStack> outputs = new ArrayList<ItemStack>();
        addCopies(outputs, snapshot.getOutputs());
        addCopies(outputs, snapshot.getContainerReturns());
        addCopies(outputs, snapshot.getByproducts());
        return outputs;
    }

    private static void addCopies(List<ItemStack> target, List<ItemStack> source) {
        for (ItemStack stack : source) {
            target.add(stack.copy());
        }
    }
}
