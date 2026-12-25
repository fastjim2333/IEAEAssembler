package com.example.ieaeassembler.assembler;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * Version boundary for Immersive Engineering's formed assembler.
 * No AE2 code should access IE fields directly.
 */
public interface AssemblerAccess {
    boolean isStructureValid();

    boolean hasEnergy(int requiredPerTick);

    boolean isIdle();

    boolean isRunning();

    boolean hasOutputSpace();

    boolean switchBlueprint(ItemStack blueprint);

    boolean selectRecipe(String recipeKey);

    int insertInputs(List<ItemStack> inputs, int expectedCrafts);

    List<ItemStack> snapshotOutputs();

    void rollbackBlueprint();

    BlockPos getMasterPos();
}
