package com.example.ieaeassembler.registry;

import com.example.ieaeassembler.IEAEAssembler;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;

public final class ModCreativeTab extends CreativeTabs {
    public static final ModCreativeTab INSTANCE = new ModCreativeTab();

    private ModCreativeTab() {
        super(IEAEAssembler.MOD_ID);
    }

    @Override
    public ItemStack getTabIconItem() {
        return ModItems.ENCODED_PATTERN == null
                ? ItemStack.EMPTY : new ItemStack(ModItems.ENCODED_PATTERN);
    }
}
