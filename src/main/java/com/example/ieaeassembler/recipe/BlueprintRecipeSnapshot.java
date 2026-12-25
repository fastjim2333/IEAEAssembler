package com.example.ieaeassembler.recipe;

import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable recipe data copied into an encoded pattern. */
public final class BlueprintRecipeSnapshot {
    private final String recipeKey;
    private final String blueprintKey;
    private final String sourceMod;
    private final String displayName;
    private final List<ItemStack> inputs;
    private final List<ItemStack> outputs;
    private final List<ItemStack> containerReturns;
    private final List<ItemStack> byproducts;
    private final List<ItemStack> catalysts;
    private final int processTicks;
    private final int energyPerTick;
    private final String recipeHash;

    public BlueprintRecipeSnapshot(String recipeKey, String blueprintKey, String sourceMod,
                                   String displayName, List<ItemStack> inputs, List<ItemStack> outputs,
                                   List<ItemStack> containerReturns, List<ItemStack> byproducts,
                                   List<ItemStack> catalysts, int processTicks, int energyPerTick,
                                   String recipeHash) {
        this.recipeKey = recipeKey;
        this.blueprintKey = blueprintKey;
        this.sourceMod = sourceMod;
        this.displayName = displayName;
        this.inputs = copyStacks(inputs);
        this.outputs = copyStacks(outputs);
        this.containerReturns = copyStacks(containerReturns);
        this.byproducts = copyStacks(byproducts);
        this.catalysts = copyStacks(catalysts);
        this.processTicks = processTicks;
        this.energyPerTick = energyPerTick;
        this.recipeHash = recipeHash;
    }

    public String getRecipeKey() {
        return recipeKey;
    }

    public String getBlueprintKey() {
        return blueprintKey;
    }

    public String getSourceMod() {
        return sourceMod;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<ItemStack> getInputs() {
        return inputs;
    }

    public List<ItemStack> getOutputs() {
        return outputs;
    }

    public List<ItemStack> getContainerReturns() {
        return containerReturns;
    }

    public List<ItemStack> getByproducts() {
        return byproducts;
    }

    public List<ItemStack> getCatalysts() {
        return catalysts;
    }

    public int getProcessTicks() {
        return processTicks;
    }

    public int getEnergyPerTick() {
        return energyPerTick;
    }

    public String getRecipeHash() {
        return recipeHash;
    }

    private static List<ItemStack> copyStacks(List<ItemStack> source) {
        List<ItemStack> copies = new ArrayList<ItemStack>(source.size());
        for (ItemStack stack : source) {
            copies.add(stack.copy());
        }
        return Collections.unmodifiableList(copies);
    }
}
