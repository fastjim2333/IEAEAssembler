package com.example.ieaeassembler.terminal;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;

public final class InterfaceScreen extends GuiContainer {
    public InterfaceScreen(InterfaceContainer container) {
        super(container);
        xSize = 176;
        ySize = 143;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xffc6c6c6);
        for (net.minecraft.inventory.Slot slot : inventorySlots.inventorySlots) {
            drawRect(guiLeft + slot.xPos - 1, guiTop + slot.yPos - 1,
                    guiLeft + slot.xPos + 17, guiTop + slot.yPos + 17, 0xff555555);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("tile.ieaeassembler.assembler_interface.name"), 8, 7, 0x303030);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }
}
