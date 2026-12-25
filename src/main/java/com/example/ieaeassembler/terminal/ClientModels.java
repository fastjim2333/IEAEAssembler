package com.example.ieaeassembler.terminal;

import com.example.ieaeassembler.IEAEAssembler;
import com.example.ieaeassembler.registry.ModBlocks;
import com.example.ieaeassembler.registry.ModItems;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = IEAEAssembler.MOD_ID, value = Side.CLIENT)
public final class ClientModels {
    private ClientModels() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        register(ModItems.BLUEPRINT_TERMINAL);
        register(ModItems.ENCODED_PATTERN);
        register(Item.getItemFromBlock(ModBlocks.ASSEMBLER_INTERFACE));
    }

    private static void register(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
