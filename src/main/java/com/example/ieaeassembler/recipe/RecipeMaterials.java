package com.example.ieaeassembler.recipe;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.ArrayList;
import java.util.List;

/** Uses copies throughout so recipe registry stacks and container capabilities stay untouched. */
public final class RecipeMaterials {
    private RecipeMaterials() {
    }

    public static ItemStack example(IngredientStack ingredient) {
        for (ItemStack choice : ingredient.getSizedStackList()) {
            if (!choice.isEmpty()) {
                return choice.copy();
            }
        }
        return ingredient.getExampleStack().copy();
    }

    public static int inputCount(IngredientStack ingredient) {
        if (ingredient.fluid == null) {
            return Math.max(1, ingredient.inputSize);
        }
        ItemStack single = example(ingredient);
        single.setCount(1);
        FluidStack fluid = FluidUtil.getFluidContained(single);
        if (fluid == null || fluid.amount <= 0 || ingredient.fluid == null || ingredient.fluid.amount <= 0) {
            return 0;
        }
        long required = ingredient.fluid.amount;
        long capacity = fluid.amount;
        long containers = required / capacity + (required % capacity == 0 ? 0 : 1);
        return containers > Integer.MAX_VALUE ? 0 : (int) containers;
    }

    public static List<ItemStack> remainders(IngredientStack ingredient, ItemStack supplied) {
        List<ItemStack> result = new ArrayList<ItemStack>();
        int fluidNeeded = ingredient.fluid == null ? 0 : ingredient.fluid.amount;
        for (int unit = 0; unit < supplied.getCount(); unit++) {
            ItemStack single = supplied.copy();
            single.setCount(1);
            if (ingredient.fluid != null) {
                IFluidHandlerItem handler = FluidUtil.getFluidHandler(single);
                FluidStack contained = FluidUtil.getFluidContained(single);
                if (handler == null || contained == null || !contained.isFluidEqual(ingredient.fluid)) {
                    throw new IllegalArgumentException("Invalid blueprint fluid container");
                }
                int amount = Math.min(fluidNeeded, contained.amount);
                FluidStack request = ingredient.fluid.copy();
                request.amount = amount;
                FluidStack drained = amount <= 0 ? null : handler.drain(request, true);
                if (drained == null || !drained.isFluidEqual(request) || drained.amount != amount) {
                    throw new IllegalArgumentException("Container cannot drain the exact recipe amount");
                }
                fluidNeeded -= amount;
                if (!handler.getContainer().isEmpty()) {
                    result.add(handler.getContainer().copy());
                }
            } else if (single.getItem().hasContainerItem(single)) {
                ItemStack remaining = single.getItem().getContainerItem(single);
                if (!remaining.isEmpty()) {
                    result.add(remaining.copy());
                }
            }
        }
        if (fluidNeeded != 0) {
            throw new IllegalArgumentException("Insufficient blueprint fluid");
        }
        return result;
    }
}
