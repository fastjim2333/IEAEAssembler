package com.example.ieaeassembler.terminal;

import com.example.ieaeassembler.machine.IEAssemblerInterfaceTile;
import com.example.ieaeassembler.registry.ModItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public final class InterfaceContainer extends Container {
    private final IEAssemblerInterfaceTile tile;

    public InterfaceContainer(EntityPlayer player, IEAssemblerInterfaceTile tile) {
        this.tile = tile;
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new SlotItemHandler(tile.getInternalInventory(), col, 8 + col * 18, 24));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 8 + col * 18, 61 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 119));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !tile.isInvalid() && player.getDistanceSq(tile.getPos()) <= 64
                && (player.world.isRemote || tile.canConfigure(player));
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (!slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (!(index < 9 ? mergeItemStack(stack, 9, inventorySlots.size(), true)
                : stack.getItem() == ModItems.ENCODED_PATTERN && mergeItemStack(stack, 0, 9, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        slot.onTake(player, stack);
        return copy;
    }
}
