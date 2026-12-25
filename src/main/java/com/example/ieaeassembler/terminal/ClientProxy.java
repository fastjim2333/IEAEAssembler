package com.example.ieaeassembler.terminal;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;

public final class ClientProxy extends CommonProxy {
    @Override
    public void receivePage(final NBTTagCompound data) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            if (Minecraft.getMinecraft().currentScreen instanceof TerminalScreen) {
                ((TerminalScreen) Minecraft.getMinecraft().currentScreen).receivePage(data);
            }
        });
    }
}
