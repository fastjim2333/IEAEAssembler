package com.example.ieaeassembler.terminal;

import appeng.api.AEApi;
import com.example.ieaeassembler.pattern.PatternCodec;
import com.example.ieaeassembler.recipe.BlueprintLibrary;
import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import com.example.ieaeassembler.registry.ModItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

import java.util.List;

/** Portable encoder. All inventory changes and recipe selection are server-owned. */
public final class TerminalContainer extends Container {
    private final EntityPlayer owner;
    private final EnumHand hand;
    private final ItemStack terminal;
    private final InventoryBasic inventory = new InventoryBasic("IE blueprint terminal", false, 2);
    private List<BlueprintRecipeSnapshot> recipes;
    private long revision;
    public int page;
    public static final int PAGE_SIZE = 6;

    public TerminalContainer(EntityPlayer player, EnumHand hand) {
        this.owner = player;
        this.hand = hand;
        this.terminal = player.getHeldItem(hand);
        reload();
        addSlotToContainer(new Slot(inventory, 0, 26, 145) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return AEApi.instance().definitions().materials().blankPattern().isSameAs(stack);
            }
        });
        addSlotToContainer(new Slot(inventory, 1, 206, 145) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 44 + col * 18, 176 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 44 + col * 18, 234));
        }
    }

    public void reload() {
        recipes = BlueprintLibrary.all();
        revision = BlueprintLibrary.getRevision();
        page = Math.min(page, Math.max(0, (recipes.size() - 1) / PAGE_SIZE));
    }

    public List<BlueprintRecipeSnapshot> getRecipes() {
        return recipes;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player == owner && player.isEntityAlive() && player.getHeldItem(hand) == terminal
                && terminal.getItem() == ModItems.BLUEPRINT_TERMINAL;
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int action) {
        if (player.world.isRemote || !canInteractWith(player)) {
            return false;
        }
        if (action == 0) {
            reload();
        } else if (action == 1) {
            if (player.isSpectator() || !player.capabilities.allowEdit) {
                return false;
            }
            BlueprintLibrary.refresh();
            reload();
        } else if (action == 2 || action == 3) {
            page += action == 2 ? -1 : 1;
            page = Math.max(0, Math.min(page, Math.max(0, (recipes.size() - 1) / PAGE_SIZE)));
        } else if (action >= 10 && action < 10 + PAGE_SIZE) {
            int index = page * PAGE_SIZE + action - 10;
            if (revision != BlueprintLibrary.getRevision()) {
                reload();
            } else if (!player.isSpectator() && index < recipes.size() && inventory.getStackInSlot(1).isEmpty()) {
                ItemStack blank = inventory.getStackInSlot(0);
                if (AEApi.instance().definitions().materials().blankPattern().isSameAs(blank)) {
                    inventory.setInventorySlotContents(1, PatternCodec.writePattern(recipes.get(index),
                            new ItemStack(ModItems.ENCODED_PATTERN)));
                    inventory.decrStackSize(0, 1);
                }
            }
        }
        detectAndSendChanges();
        TerminalNetwork.sendPage(player, this);
        return true;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (!slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        boolean moved = index < 2 ? mergeItemStack(stack, 2, inventorySlots.size(), true)
                : inventorySlots.get(0).isItemValid(stack) && mergeItemStack(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!player.world.isRemote) {
            clearContainer(player, player.world, inventory);
        }
    }
}
