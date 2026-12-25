package com.example.ieaeassembler;

import com.example.ieaeassembler.registry.ModItems;
import com.example.ieaeassembler.registry.ModBlocks;
import com.example.ieaeassembler.assembler.IEBlueprintBridgeRecipe;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import com.example.ieaeassembler.recipe.BlueprintLibrary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = IEAEAssembler.MOD_ID, name = IEAEAssembler.NAME, version = IEAEAssembler.VERSION,
        dependencies = "required-after:appliedenergistics2;required-after:immersiveengineering@[0.12-98]")
public final class IEAEAssembler {
    @Mod.Instance(IEAEAssembler.MOD_ID)
    public static IEAEAssembler instance;
    @net.minecraftforge.fml.common.SidedProxy(
            clientSide = "com.example.ieaeassembler.terminal.ClientProxy",
            serverSide = "com.example.ieaeassembler.terminal.CommonProxy")
    public static com.example.ieaeassembler.terminal.CommonProxy proxy;
    public static final String MOD_ID = "ieaeassembler";
    public static final String NAME = "IE Assembler Automation for AE2";
    public static final String VERSION = "0.1.0";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        IEBlueprintBridgeRecipe.registerAdapter();
        ModItems.register();
        ModBlocks.registerTileEntities();
        com.example.ieaeassembler.terminal.TerminalNetwork.register();
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this,
                new com.example.ieaeassembler.terminal.GuiHandler());
        LOGGER.info("Initialized IE assembler automation for Minecraft 1.12.2");
    }

    @Mod.EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        BlueprintLibrary.refresh();
        LOGGER.info("IE/AE2 recipe integration is ready");
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        BlueprintLibrary.refresh();
        LOGGER.info("Indexed {} IE blueprint recipes", BlueprintLibrary.all().size());
    }
}
