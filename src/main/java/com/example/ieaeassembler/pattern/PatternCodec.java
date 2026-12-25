package com.example.ieaeassembler.pattern;

import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Reads and writes the versioned NBT payload carried by an IE encoded pattern. */
public final class PatternCodec {
    public static final String ROOT = "IEAEPattern";
    public static final int SCHEMA_VERSION = 1;

    private PatternCodec() {
    }

    public static boolean hasPatternData(ItemStack stack) {
        return !stack.isEmpty() && stack.hasTagCompound()
                && stack.getTagCompound().hasKey(ROOT, Constants.NBT.TAG_COMPOUND);
    }

    public static BlueprintRecipeSnapshot readSnapshot(ItemStack pattern) {
        if (!hasPatternData(pattern)) {
            return null;
        }
        NBTTagCompound root = pattern.getTagCompound().getCompoundTag(ROOT);
        if (root.getInteger("schemaVersion") != SCHEMA_VERSION
                || !"IE_ASSEMBLER".equals(root.getString("patternType"))) {
            return null;
        }
        return new BlueprintRecipeSnapshot(
                root.getString("recipeKey"),
                root.getString("blueprintKey"),
                root.getString("sourceMod"),
                root.getString("displayName"),
                readStacks(root, "inputs"),
                readStacks(root, "outputs"),
                readStacks(root, "containerReturns"),
                readStacks(root, "byproducts"),
                readStacks(root, "catalysts"),
                root.getInteger("processTicks"),
                root.getInteger("energyPerTick"),
                root.getString("recipeHash"));
    }

    public static ItemStack writePattern(BlueprintRecipeSnapshot snapshot, ItemStack target) {
        NBTTagCompound root = new NBTTagCompound();
        root.setInteger("schemaVersion", SCHEMA_VERSION);
        root.setString("patternType", "IE_ASSEMBLER");
        root.setString("recipeKey", snapshot.getRecipeKey());
        root.setString("blueprintKey", snapshot.getBlueprintKey());
        root.setString("displayName", snapshot.getDisplayName());
        root.setString("sourceMod", snapshot.getSourceMod());
        root.setString("recipeHash", snapshot.getRecipeHash());
        root.setInteger("processTicks", snapshot.getProcessTicks());
        root.setInteger("energyPerTick", snapshot.getEnergyPerTick());
        writeStacks(root, "inputs", snapshot.getInputs());
        writeStacks(root, "outputs", snapshot.getOutputs());
        writeStacks(root, "containerReturns", snapshot.getContainerReturns());
        writeStacks(root, "byproducts", snapshot.getByproducts());
        writeStacks(root, "catalysts", snapshot.getCatalysts());
        target.setTagInfo(ROOT, root);
        return target;
    }

    private static List<ItemStack> readStacks(NBTTagCompound root, String key) {
        if (!root.hasKey(key, Constants.NBT.TAG_LIST)) {
            return Collections.emptyList();
        }
        NBTTagList list = root.getTagList(key, Constants.NBT.TAG_COMPOUND);
        List<ItemStack> result = new ArrayList<ItemStack>(list.tagCount());
        for (int index = 0; index < list.tagCount(); index++) {
            ItemStack stack = new ItemStack(list.getCompoundTagAt(index));
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }

    private static void writeStacks(NBTTagCompound root, String key, List<ItemStack> stacks) {
        NBTTagList list = new NBTTagList();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                list.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
        }
        root.setTag(key, list);
    }
}
