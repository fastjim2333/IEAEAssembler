package com.example.ieaeassembler.terminal;

import com.example.ieaeassembler.IEAEAssembler;
import com.example.ieaeassembler.pattern.PatternCodec;
import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import com.example.ieaeassembler.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class TerminalNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(IEAEAssembler.MOD_ID);

    private TerminalNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(PageHandler.class, Page.class, 0, Side.CLIENT);
    }

    public static void sendPage(EntityPlayer player, TerminalContainer container) {
        if (!(player instanceof EntityPlayerMP)) {
            return;
        }
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("window", container.windowId);
        data.setInteger("page", container.page);
        data.setInteger("pages", Math.max(1, (container.getRecipes().size() + TerminalContainer.PAGE_SIZE - 1)
                / TerminalContainer.PAGE_SIZE));
        data.setLong("revision", com.example.ieaeassembler.recipe.BlueprintLibrary.getRevision());
        NBTTagList rows = new NBTTagList();
        for (int i = container.page * TerminalContainer.PAGE_SIZE;
             i < container.getRecipes().size() && i < (container.page + 1) * TerminalContainer.PAGE_SIZE; i++) {
            BlueprintRecipeSnapshot snapshot = container.getRecipes().get(i);
            ItemStack encoded = PatternCodec.writePattern(snapshot, new ItemStack(ModItems.ENCODED_PATTERN));
            rows.appendTag(encoded.writeToNBT(new NBTTagCompound()));
        }
        data.setTag("rows", rows);
        CHANNEL.sendTo(new Page(data), (EntityPlayerMP) player);
    }

    public static final class Page implements IMessage {
        public NBTTagCompound data;

        public Page() {
        }

        private Page(NBTTagCompound data) {
            this.data = data;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            data = ByteBufUtils.readTag(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeTag(buf, data);
        }
    }

    public static final class PageHandler implements IMessageHandler<Page, IMessage> {
        @Override
        public IMessage onMessage(Page message, MessageContext context) {
            IEAEAssembler.proxy.receivePage(message.data);
            return null;
        }
    }
}
