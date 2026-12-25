package com.example.ieaeassembler.pattern;

import appeng.api.implementations.ICraftingPatternItem;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import com.example.ieaeassembler.registry.ModCreativeTab;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class IEEncodedPatternItem extends Item implements ICraftingPatternItem {
    public IEEncodedPatternItem() {
        setMaxStackSize(1);
        setCreativeTab(ModCreativeTab.INSTANCE);
    }

    @Override
    public ICraftingPatternDetails getPatternForItem(ItemStack stack, World world) {
        if (PatternCodec.readSnapshot(stack) == null) {
            return null;
        }
        return new IEPatternDetails(stack);
    }
}
