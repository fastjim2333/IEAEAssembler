package com.example.ieaeassembler.registry;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.example.ieaeassembler.recipe.BlueprintLibrary;

/** Portable terminal item reserved for the independent encoder GUI. */
public final class IEBlueprintTerminalItem extends Item {
    public IEBlueprintTerminalItem() {
        setMaxStackSize(1);
        setCreativeTab(ModCreativeTab.INSTANCE);
    }

    public static java.util.List<com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot> getSharedLibrary() {
        return BlueprintLibrary.all();
    }

    public static void refreshSharedLibrary() {
        BlueprintLibrary.refresh();
    }

    public static ItemStack encode(com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot snapshot,
                                   ItemStack blankPattern) {
        if (snapshot == null || blankPattern == null || blankPattern.isEmpty()
                || !appeng.api.AEApi.instance().definitions().materials().blankPattern().isSameAs(blankPattern)) {
            return ItemStack.EMPTY;
        }
        ItemStack encoded = new ItemStack(ModItems.ENCODED_PATTERN);
        return com.example.ieaeassembler.pattern.PatternCodec.writePattern(snapshot, encoded);
    }

    @Override
    public net.minecraft.util.ActionResult<ItemStack> onItemRightClick(net.minecraft.world.World world,
            net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.EnumHand hand) {
        if (!world.isRemote) {
            player.openGui(com.example.ieaeassembler.IEAEAssembler.instance, 0, world,
                    hand == net.minecraft.util.EnumHand.OFF_HAND ? 1 : 0, 0, 0);
        }
        return new net.minecraft.util.ActionResult<ItemStack>(net.minecraft.util.EnumActionResult.SUCCESS,
                player.getHeldItem(hand));
    }
}
