package com.example.ieaeassembler.registry;

import com.example.ieaeassembler.IEAEAssembler;
import com.example.ieaeassembler.pattern.IEEncodedPatternItem;
import com.example.ieaeassembler.registry.IEBlueprintTerminalItem;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry.ObjectHolder;

@ObjectHolder(IEAEAssembler.MOD_ID)
public final class ModItems {
    public static final Item ENCODED_PATTERN = null;
    public static final Item BLUEPRINT_TERMINAL = null;

    private ModItems() {
    }

    public static void register() {
        // Registry subscribers are discovered through the mod event bus.
    }

    @Mod.EventBusSubscriber(modid = IEAEAssembler.MOD_ID)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void registerItems(RegistryEvent.Register<Item> event) {
            event.getRegistry().register(new IEEncodedPatternItem()
                    .setRegistryName(IEAEAssembler.MOD_ID, "encoded_pattern")
                    .setUnlocalizedName(IEAEAssembler.MOD_ID + ".encoded_pattern"));
            event.getRegistry().register(new IEBlueprintTerminalItem()
                    .setRegistryName(IEAEAssembler.MOD_ID, "blueprint_terminal")
                    .setUnlocalizedName(IEAEAssembler.MOD_ID + ".blueprint_terminal"));
        }
    }
}
