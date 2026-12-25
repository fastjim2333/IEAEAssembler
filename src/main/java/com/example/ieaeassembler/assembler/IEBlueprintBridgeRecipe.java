package com.example.ieaeassembler.assembler;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.api.tool.AssemblerHandler;
import blusunrize.immersiveengineering.common.util.Utils;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityAssembler;
import com.example.ieaeassembler.recipe.RecipeMaterials;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Runtime-only adapter. It can be selected by IE's AssemblerHandler, but never matches a crafting table. */
public final class IEBlueprintBridgeRecipe implements IRecipe {
    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("IEAEAssembler");
    private final BlueprintCraftingRecipe recipe;
    private final String recipeKey;
    private final TileEntityAssembler master;

    public IEBlueprintBridgeRecipe(BlueprintCraftingRecipe recipe, String recipeKey, TileEntityAssembler master) {
        this.recipe = recipe;
        this.recipeKey = recipeKey;
        this.master = master;
    }

    public String getRecipeKey() {
        return recipeKey;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        if (!(inv instanceof Utils.InventoryCraftingFalse) || inv.getSizeInventory() != 9) {
            return false;
        }
        NonNullList<ItemStack> stacks = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            stacks.set(i, inv.getStackInSlot(i));
        }
        return recipe.matchesRecipe(stacks);
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return recipe.output.copy();
    }

    @Override
    public boolean canFit(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return recipe.output.copy();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        NonNullList<ItemStack> remaining = NonNullList.create();
        List<IngredientStack> ingredients = recipe.getFormattedInputs();
        int mode = master.getTileData().getInteger("IEAEMode");
        if (mode < 0 || mode >= master.patterns.length) {
            throw new IllegalStateException("Invalid active assembler mode");
        }
        for (int slot = 0; slot < ingredients.size(); slot++) {
            // IE retains only the last split stack in its consumed grid. The exact
            // ghost query records the full amount committed for this operation.
            remaining.addAll(RecipeMaterials.remainders(ingredients.get(slot), master.patterns[mode].inv.get(slot)));
        }
        List<ItemStack> outputs = recipe.getItemOutputs();
        for (int slot = 1; outputs != null && slot < outputs.size(); slot++) {
            if (!outputs.get(slot).isEmpty()) {
                remaining.add(outputs.get(slot).copy());
            }
        }
        // The assembler calls this after committing consumption and before routing all outputs.
        if (inv instanceof Utils.InventoryCraftingFalse && master.getWorld() != null
                && !master.getWorld().isRemote) {
            master.getTileData().setLong("IEAECompleted", master.getTileData().getLong("IEAECompleted") + 1);
            master.markDirty();
        }
        return remaining;
    }

    private AssemblerHandler.RecipeQuery[] queries(NonNullList<ItemStack> ghostInputs) {
        if (!recipeKey.equals(master.getTileData().getString("IEAEActiveRecipe"))
                || master.getTileData().getLong("IEAECompleted") >= master.getTileData().getLong("IEAELimit")) {
            LOGGER.debug("Assembler query rejected task state, key={}, active={}, completed={}, limit={}", recipeKey,
                    master.getTileData().getString("IEAEActiveRecipe"), master.getTileData().getLong("IEAECompleted"),
                    master.getTileData().getLong("IEAELimit"));
            return null;
        }
        net.minecraft.util.math.BlockPos owner = net.minecraft.util.math.BlockPos.fromLong(
                master.getTileData().getLong("IEAEOwner"));
        if (!master.getWorld().isBlockLoaded(owner)) {
            return null;
        }
        net.minecraft.tileentity.TileEntity tile = master.getWorld().getTileEntity(owner);
        if (!(tile instanceof com.example.ieaeassembler.machine.IEAssemblerInterfaceTile)
                || !((com.example.ieaeassembler.machine.IEAssemblerInterfaceTile) tile)
                .ownsTask(master.getPos(), recipeKey)) {
            return null;
        }
        List<AssemblerHandler.RecipeQuery> queries = new ArrayList<AssemblerHandler.RecipeQuery>();
        for (int slot = 0; slot < recipe.getFormattedInputs().size(); slot++) {
            ItemStack ghost = ghostInputs.get(slot);
            if (ghost.isEmpty()) {
                LOGGER.warn("Assembler query rejected empty component slot {}, key={}", slot, recipeKey);
                return null;
            }
            // Item queries keep filled containers out of IE's tank fallback path.
            IngredientStack exact = new IngredientStack(ghost.copy()).setUseNBT(true);
            queries.add(new AssemblerHandler.RecipeQuery(exact, ghost.getCount()));
        }
        LOGGER.debug("Assembler query accepted, key={}, queries={}", recipeKey, queries);
        return queries.toArray(new AssemblerHandler.RecipeQuery[queries.size()]);
    }

    @Override
    public NonNullList<net.minecraft.item.crafting.Ingredient> getIngredients() {
        NonNullList<net.minecraft.item.crafting.Ingredient> ingredients = NonNullList.create();
        for (IngredientStack input : recipe.getFormattedInputs()) {
            ingredients.add(input.toRecipeIngredient());
        }
        return ingredients;
    }

    @Override
    public IEBlueprintBridgeRecipe setRegistryName(ResourceLocation name) {
        throw new UnsupportedOperationException("Bridge recipes are not registry entries");
    }

    @Override
    public ResourceLocation getRegistryName() {
        return new ResourceLocation("ieaeassembler", "bridge/" + recipeKey);
    }

    @Override
    public Class<IRecipe> getRegistryType() {
        return IRecipe.class;
    }

    public static void registerAdapter() {
        AssemblerHandler.registerRecipeAdapter(IEBlueprintBridgeRecipe.class,
                new AssemblerHandler.IRecipeAdapter<IEBlueprintBridgeRecipe>() {
                    @Override
                    public AssemblerHandler.RecipeQuery[] getQueriedInputs(
                            IEBlueprintBridgeRecipe bridge, NonNullList<ItemStack> ghostInputs) {
                        return bridge.queries(ghostInputs);
                    }
                });
    }

}
