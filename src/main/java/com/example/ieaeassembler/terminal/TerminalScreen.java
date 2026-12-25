package com.example.ieaeassembler.terminal;

import com.example.ieaeassembler.pattern.PatternCodec;
import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextFormatting;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class TerminalScreen extends GuiContainer {
    private final List<BlueprintRecipeSnapshot> rows = new ArrayList<BlueprintRecipeSnapshot>();
    private int page;
    private int pages = 1;

    public TerminalScreen(TerminalContainer container) {
        super(container);
        xSize = 256;
        ySize = 258;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        buttonList.add(new GuiButton(1, guiLeft + 178, guiTop + 5, 70, 20, I18n.format("ieae.refresh")));
        buttonList.add(new GuiButton(2, guiLeft + 8, guiTop + 115, 35, 20, "<"));
        buttonList.add(new GuiButton(3, guiLeft + 213, guiTop + 115, 35, 20, ">"));
        for (int row = 0; row < TerminalContainer.PAGE_SIZE; row++) {
            buttonList.add(new GuiButton(10 + row, guiLeft + 199, guiTop + 29 + row * 14,
                    49, 13, I18n.format("ieae.encode")));
        }
        mc.playerController.sendEnchantPacket(inventorySlots.windowId, 0);
    }

    public void receivePage(NBTTagCompound data) {
        if (data == null || data.getInteger("window") != inventorySlots.windowId) {
            return;
        }
        page = data.getInteger("page");
        pages = data.getInteger("pages");
        rows.clear();
        NBTTagList list = data.getTagList("rows", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            BlueprintRecipeSnapshot snapshot = PatternCodec.readSnapshot(new ItemStack(list.getCompoundTagAt(i)));
            if (snapshot != null) {
                rows.add(snapshot);
            }
        }
        for (GuiButton button : buttonList) {
            if (button.id >= 10) {
                button.enabled = button.id - 10 < rows.size();
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        mc.playerController.sendEnchantPacket(inventorySlots.windowId, button.id);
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
        fontRenderer.drawString(I18n.format("ieae.terminal"), 8, 10, 0x303030);
        fontRenderer.drawString((page + 1) + " / " + pages, 110, 121, 0x303030);
        fontRenderer.drawString(I18n.format("ieae.blank"), 8, 136, 0x303030);
        fontRenderer.drawString(I18n.format("ieae.encoded"), 177, 136, 0x303030);
        for (int row = 0; row < rows.size(); row++) {
            String label = rows.get(row).getDisplayName();
            fontRenderer.drawString(fontRenderer.trimStringToWidth(label, 182), 8, 32 + row * 14, 0x202020);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        int row = (mouseY - guiTop - 29) / 14;
        if (mouseX >= guiLeft + 8 && mouseX < guiLeft + 196 && mouseY >= guiTop + 29
                && row >= 0 && row < rows.size()) {
            BlueprintRecipeSnapshot snapshot = rows.get(row);
            List<String> tooltip = new ArrayList<String>();
            tooltip.add(snapshot.getDisplayName());
            for (ItemStack input : snapshot.getInputs()) {
                tooltip.add(TextFormatting.GRAY + "- " + input.getCount() + " x " + input.getDisplayName());
            }
            for (ItemStack output : snapshot.getOutputs()) {
                tooltip.add(TextFormatting.GREEN + "+ " + output.getCount() + " x " + output.getDisplayName());
            }
            for (ItemStack output : snapshot.getContainerReturns()) {
                tooltip.add(TextFormatting.YELLOW + "+ " + output.getCount() + " x " + output.getDisplayName());
            }
            drawHoveringText(tooltip, mouseX, mouseY);
        }
    }
}
