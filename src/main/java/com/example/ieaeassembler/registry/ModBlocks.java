package com.example.ieaeassembler.registry;

import com.example.ieaeassembler.IEAEAssembler;
import com.example.ieaeassembler.machine.IEAssemblerInterfaceTile;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@GameRegistry.ObjectHolder(IEAEAssembler.MOD_ID)
public final class ModBlocks {
    public static final Block ASSEMBLER_INTERFACE = null;

    private ModBlocks() {
    }

    public static void registerTileEntities() {
        GameRegistry.registerTileEntity(IEAssemblerInterfaceTile.class,
                new ResourceLocation(IEAEAssembler.MOD_ID, "assembler_interface"));
    }

    @Mod.EventBusSubscriber(modid = IEAEAssembler.MOD_ID)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void registerBlocks(RegistryEvent.Register<Block> event) {
            event.getRegistry().register(new AssemblerInterfaceBlock()
                    .setRegistryName(IEAEAssembler.MOD_ID, "assembler_interface")
                    .setUnlocalizedName(IEAEAssembler.MOD_ID + ".assembler_interface"));
        }

        @SubscribeEvent
        public static void registerItemBlocks(RegistryEvent.Register<net.minecraft.item.Item> event) {
            Block block = ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(IEAEAssembler.MOD_ID, "assembler_interface"));
            if (block == null) {
                throw new IllegalStateException("Assembler interface block was not registered");
            }
            event.getRegistry().register(new ItemBlock(block)
                    .setRegistryName(IEAEAssembler.MOD_ID, "assembler_interface"));
        }
    }

    private static final class AssemblerInterfaceBlock extends Block {
        private AssemblerInterfaceBlock() {
            super(Material.IRON);
            setHardness(3.0F);
            setResistance(10.0F);
            setCreativeTab(ModCreativeTab.INSTANCE);
        }

        @Override
        public boolean onBlockActivated(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                net.minecraft.block.state.IBlockState state, net.minecraft.entity.player.EntityPlayer player,
                net.minecraft.util.EnumHand hand, net.minecraft.util.EnumFacing side, float hitX, float hitY, float hitZ) {
            if (!world.isRemote) {
                player.openGui(IEAEAssembler.instance, 1, world, pos.getX(), pos.getY(), pos.getZ());
            }
            return true;
        }

        @Override
        public void breakBlock(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                               net.minecraft.block.state.IBlockState state) {
            net.minecraft.tileentity.TileEntity tile = world.getTileEntity(pos);
            if (!world.isRemote && tile instanceof IEAssemblerInterfaceTile) {
                net.minecraftforge.items.IItemHandler inventory = ((IEAssemblerInterfaceTile) tile).getInternalInventory();
                for (int slot = 0; slot < inventory.getSlots(); slot++) {
                    net.minecraft.item.ItemStack stack = inventory.extractItem(slot, Integer.MAX_VALUE, false);
                    if (!stack.isEmpty()) {
                        net.minecraft.inventory.InventoryHelper.spawnItemStack(world,
                                pos.getX(), pos.getY(), pos.getZ(), stack);
                    }
                }
            }
            super.breakBlock(world, pos, state);
        }

        @Override
        public boolean hasTileEntity(net.minecraft.block.state.IBlockState state) {
            return true;
        }

        @Override
        public net.minecraft.tileentity.TileEntity createTileEntity(net.minecraft.world.World world,
                                                                      net.minecraft.block.state.IBlockState state) {
            return new IEAssemblerInterfaceTile();
        }
    }
}
