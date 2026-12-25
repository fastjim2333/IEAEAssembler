package com.example.ieaeassembler.terminal;

import com.example.ieaeassembler.machine.IEAssemblerInterfaceTile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public final class GuiHandler implements IGuiHandler {
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 0) {
            return new TerminalContainer(player, x == 1 ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
        }
        if (id == 1 && world.getTileEntity(new BlockPos(x, y, z)) instanceof IEAssemblerInterfaceTile) {
            IEAssemblerInterfaceTile tile = (IEAssemblerInterfaceTile) world.getTileEntity(new BlockPos(x, y, z));
            return tile.canConfigure(player) ? new InterfaceContainer(player, tile) : null;
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 0) {
            return new TerminalScreen(new TerminalContainer(player, x == 1 ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND));
        }
        if (id == 1 && world.getTileEntity(new BlockPos(x, y, z)) instanceof IEAssemblerInterfaceTile) {
            return new InterfaceScreen(new InterfaceContainer(player,
                    (IEAssemblerInterfaceTile) world.getTileEntity(new BlockPos(x, y, z))));
        }
        return null;
    }
}
