package com.example.ieaeassembler.assembler;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityAutoWorkbench;
import com.example.ieaeassembler.recipe.BlueprintRecipeFactory;
import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import com.example.ieaeassembler.recipe.RecipeMaterials;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/** IE 0.12-98 adapter for the blueprint-driven AutoWorkbench. */
public final class IEAssemblerAccess implements AssemblerAccess {
    private final TileEntityAutoWorkbench master;
    private final TileEntity inputDummy;
    private final TileEntity outputDummy;
    private final EnumFacing inputSide;
    private final EnumFacing outputSide;
    private final BlueprintCraftingRecipe recipe;
    private final String recipeKey;
    private final ItemStack previousBlueprint;
    private final int previousSelectedRecipe;
    private boolean changed;

    private IEAssemblerAccess(TileEntityAutoWorkbench master, TileEntity input, TileEntity output,
                              EnumFacing inputSide, EnumFacing outputSide,
                              BlueprintCraftingRecipe recipe, String recipeKey) {
        this.master = master;
        this.inputDummy = input;
        this.outputDummy = output;
        this.inputSide = inputSide;
        this.outputSide = outputSide;
        this.recipe = recipe;
        this.recipeKey = recipeKey;
        this.previousBlueprint = master.inventory.get(0).copy();
        this.previousSelectedRecipe = master.selectedRecipe;
    }

    public static IEAssemblerAccess find(TileEntity origin, BlueprintCraftingRecipe recipe, String recipeKey) {
        if (origin == null || origin.getWorld() == null || recipe == null) return null;
        BlockPos center = origin.getPos();
        for (int dx = -3; dx <= 3; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) {
            TileEntity tile = origin.getWorld().getTileEntity(center.add(dx, dy, dz));
            if (!(tile instanceof TileEntityAutoWorkbench) || !((TileEntityAutoWorkbench) tile).formed) continue;
            TileEntityAutoWorkbench master;
            try {
                master = ((TileEntityAutoWorkbench) tile).master();
            } catch (RuntimeException invalidPart) {
                continue;
            }
            if (master == null || !master.formed || master.isDummy()) continue;
            if (origin instanceof TileEntityAutoWorkbench && master != origin) continue;
            EnumFacing facing = master.facing;
            TileEntity input = origin.getWorld().getTileEntity(master.getBlockPosForPos(9));
            // Position 9 is IE's only insertion part. IE exposes its insertion
            // handler regardless of the queried side, so the side is only kept
            // for the capability call and does not identify the machine.
            if (input == null) continue;
            EnumFacing inputSide = facing.getOpposite();
            if (!(origin instanceof TileEntityAutoWorkbench)) {
                // Position 9 is IE's insertion port, but the multiblock exposes
                // its item handler on every face. Find which face actually
                // touches the AE interface instead of assuming one orientation.
                EnumFacing touchingSide = null;
                for (EnumFacing side : EnumFacing.values()) {
                    if (input.getPos().offset(side).equals(origin.getPos())) {
                        touchingSide = side;
                        break;
                    }
                }
                if (touchingSide == null) continue;
                inputSide = touchingSide;
            }
            EnumFacing outputSide = master.getIsMirrored() ? facing.rotateYCCW() : facing.rotateY();
            if (!input.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, inputSide)) continue;
            TileEntity output = findOutputTile(origin, master, facing);
            return new IEAssemblerAccess(master, input, output, inputSide, outputSide.getOpposite(), recipe, recipeKey);
        }
        return null;
    }

    private static TileEntity findOutputTile(TileEntity origin, TileEntityAutoWorkbench master,
                                             EnumFacing facing) {
        EnumFacing outputSide = master.getIsMirrored() ? facing.rotateYCCW() : facing.rotateY();
        TileEntity output = origin.getWorld().getTileEntity(master.getPos().offset(outputSide, 2));
        return hasItemHandler(output, outputSide.getOpposite()) ? output : null;
    }

    private static boolean hasItemHandler(TileEntity tile, EnumFacing side) {
        return tile != null && tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
    }

    private int recipeIndex() {
        BlueprintCraftingRecipe[] recipes = BlueprintCraftingRecipe.findRecipes(recipe.blueprintCategory);
        for (int i = 0; i < recipes.length; i++) {
            if (recipes[i] == recipe || recipeKey.equals(BlueprintRecipeFactory.snapshot(recipes[i]).getRecipeKey())) return i;
        }
        return -1;
    }

    @Override
    public boolean isStructureValid() {
        return !master.isInvalid() && master.formed && master.master() == master
                && !inputDummy.isInvalid()
                && inputDummy.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, inputSide);
    }

    @Override
    public boolean hasEnergy(int requiredPerTick) {
        return master.energyStorage.getEnergyStored()
                >= blusunrize.immersiveengineering.common.Config.IEConfig.Machines.assembler_consumption;
    }

    @Override
    public boolean isIdle() {
        // AutoWorkbench skips its entire recipe-start tick while redstone-disabled.
        // Do not let AE2 reserve a crafting job that the machine cannot begin.
        if (!isStructureValid() || master.isRSDisabled() || !master.processQueue.isEmpty()) return false;
        if (master.getTileData().hasKey("IEAEActiveRecipe")) {
            BlockPos owner = BlockPos.fromLong(master.getTileData().getLong("IEAEOwner"));
            if (master.getWorld().isBlockLoaded(owner)) {
                TileEntity tile = master.getWorld().getTileEntity(owner);
                if (tile instanceof com.example.ieaeassembler.machine.IEAssemblerInterfaceTile
                        && ((com.example.ieaeassembler.machine.IEAssemblerInterfaceTile) tile)
                        .ownsTask(master.getPos(), master.getTileData().getString("IEAEActiveRecipe"))) return false;
                master.getTileData().removeTag("IEAEActiveRecipe");
                master.getTileData().removeTag("IEAEOwner");
                master.markDirty();
            }
        }
        return true;
    }

    @Override
    public boolean isRunning() {
        return !master.processQueue.isEmpty();
    }

    public boolean isTaskComplete() {
        return master.processQueue.isEmpty() && inputsEmpty();
    }

    public long completedCrafts() {
        return Math.max(0, master.getTileData().getLong("IEAECompleted")
                - master.getTileData().getLong("IEAEStartCount"));
    }

    private boolean flushRemainingOutputs() {
        return inputsEmpty();
    }

    private boolean inputsEmpty() {
        for (int slot = 1; slot <= 16; slot++) {
            if (!master.inventory.get(slot).isEmpty()) return false;
        }
        return true;
    }

    public void beginTask(int crafts, BlockPos owner) {
        long completed = master.getTileData().getLong("IEAECompleted");
        master.getTileData().setLong("IEAEStartCount", completed);
        master.getTileData().setLong("IEAELimit", completed + crafts);
        master.getTileData().setString("IEAEActiveRecipe", recipeKey);
        master.getTileData().setLong("IEAEOwner", owner.toLong());
        master.markDirty();
    }

    public void stopTask() {
        if (recipeKey.equals(master.getTileData().getString("IEAEActiveRecipe"))) {
            master.getTileData().removeTag("IEAEActiveRecipe");
            master.getTileData().removeTag("IEAEOwner");
        }
        master.markDirty();
    }

    public boolean restoreTask(BlockPos owner) {
        if (!recipeKey.equals(master.getTileData().getString("IEAEActiveRecipe"))
                || (master.getTileData().hasKey("IEAEOwner")
                && master.getTileData().getLong("IEAEOwner") != owner.toLong())) return false;
        master.getTileData().setLong("IEAEOwner", owner.toLong());
        master.selectedRecipe = recipeIndex();
        master.markDirty();
        return master.selectedRecipe >= 0;
    }

    @Override
    public boolean hasOutputSpace() {
        // AutoWorkbench has no output inventory. IE pushes finished products
        // to the external target from doProcessOutput(), or drops leftovers.
        return true;
    }

    @Override
    public boolean switchBlueprint(ItemStack blueprint) {
        if (!isStructureValid() || !isIdle() || blueprint == null || blueprint.isEmpty()) return false;
        ItemStack expected = BlueprintCraftingRecipe.getTypedBlueprint(recipe.blueprintCategory);
        if (!ItemStack.areItemsEqual(blueprint, expected) || !ItemStack.areItemStackTagsEqual(blueprint, expected)) return false;
        master.getTileData().setBoolean("IEAEHasPreviousBlueprint", true);
        master.getTileData().setString("IEAEPreviousBlueprintRecipe", recipeKey);
        master.getTileData().setTag("IEAEPreviousBlueprint", previousBlueprint.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
        master.getTileData().setInteger("IEAEPreviousSelectedRecipe", previousSelectedRecipe);
        master.inventory.set(0, blueprint.copy());
        changed = true;
        master.markDirty();
        return true;
    }

    @Override
    public boolean selectRecipe(String requestedKey) {
        if (!isStructureValid() || !recipeKey.equals(requestedKey)) return false;
        int index = recipeIndex();
        if (index < 0) return false;
        master.selectedRecipe = index;
        master.markDirty();
        return true;
    }

    @Override
    public int insertInputs(List<ItemStack> inputs, int expectedCrafts) {
        if (!isStructureValid() || inputs == null || inputs.isEmpty() || inputs.size() > 16 || expectedCrafts < 1) return 0;
        for (int slot = 1; slot <= 16; slot++) if (!master.inventory.get(slot).isEmpty()) return 0;
        List<IngredientStack> recipeInputs = recipe.getFormattedInputs();
        if (inputs.size() != recipeInputs.size()) return 0;
        ItemStackHandler staged = new ItemStackHandler(16);
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack stack = inputs.get(i);
            int count = BlueprintRecipeFactory.getPatternInputCount(recipeInputs.get(i));
            ItemStack example = RecipeMaterials.example(recipeInputs.get(i));
            if (stack.isEmpty() || count < 1 || (long) count * expectedCrafts != stack.getCount()) return 0;
            example.setCount(1);
            ItemStack unit = stack.copy();
            unit.setCount(1);
            if (!ItemStack.areItemStacksEqual(example, unit)) return 0;
            ItemStack remaining = stack.copy();
            for (int slot = 0; slot < 16 && !remaining.isEmpty(); slot++) remaining = staged.insertItem(slot, remaining, false);
            if (!remaining.isEmpty()) return 0;
        }
        ItemStackHandler reserved = new ItemStackHandler(16);
        reserved.deserializeNBT(staged.serializeNBT());
        BlueprintRecipeSnapshot snapshot = BlueprintRecipeFactory.snapshot(recipe);
        List<ItemStack> products = new ArrayList<ItemStack>(snapshot.getOutputs());
        products.addAll(snapshot.getContainerReturns());
        for (ItemStack product : products) {
            long amount = (long) product.getCount() * expectedCrafts;
            if (amount > Integer.MAX_VALUE) return 0;
            ItemStack remaining = product.copy();
            remaining.setCount((int) amount);
            for (int slot = 0; slot < 16 && !remaining.isEmpty(); slot++) remaining = reserved.insertItem(slot, remaining, false);
            if (!remaining.isEmpty()) return 0;
        }
        for (int slot = 0; slot < 16; slot++) master.inventory.set(slot + 1, staged.getStackInSlot(slot).copy());
        master.markDirty();
        return inputs.size();
    }

    @Override
    public List<ItemStack> snapshotOutputs() {
        List<ItemStack> result = new ArrayList<ItemStack>();
        IItemHandler output = outputDummy == null ? null
                : outputDummy.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, outputSide);
        if (output != null) for (int slot = 0; slot < output.getSlots(); slot++) {
            ItemStack stack = output.getStackInSlot(slot);
            if (!stack.isEmpty()) result.add(stack.copy());
        }
        return result;
    }

    @Override
    public void rollbackBlueprint() {
        if (!master.getTileData().getBoolean("IEAEHasPreviousBlueprint")
                || !recipeKey.equals(master.getTileData().getString("IEAEPreviousBlueprintRecipe"))) return;
        net.minecraft.nbt.NBTTagCompound saved = master.getTileData().getCompoundTag("IEAEPreviousBlueprint");
        ItemStack restore = saved.hasNoTags() ? ItemStack.EMPTY : new ItemStack(saved);
        master.inventory.set(0, restore);
        master.selectedRecipe = master.getTileData().getInteger("IEAEPreviousSelectedRecipe");
        master.getTileData().removeTag("IEAEHasPreviousBlueprint");
        master.getTileData().removeTag("IEAEPreviousBlueprintRecipe");
        master.getTileData().removeTag("IEAEPreviousBlueprint");
        master.getTileData().removeTag("IEAEPreviousSelectedRecipe");
        changed = false;
        master.markDirty();
    }

    @Override
    public BlockPos getMasterPos() {
        return master.getPos();
    }

    public TileEntityAutoWorkbench getMaster() {
        return master;
    }
}
