package com.example.ieaeassembler.machine;

import appeng.api.networking.GridFlags;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingProviderHelper;
import appeng.api.util.AECableType;
import appeng.api.util.DimensionalCoord;
import appeng.me.helpers.AENetworkProxy;
import appeng.tile.grid.AENetworkInvTile;
import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import com.example.ieaeassembler.assembler.AssemblerState;
import com.example.ieaeassembler.assembler.IEAssemblerAccess;
import com.example.ieaeassembler.pattern.IEEncodedPatternItem;
import com.example.ieaeassembler.pattern.PatternCodec;
import com.example.ieaeassembler.recipe.BlueprintRecipeFactory;
import com.example.ieaeassembler.recipe.BlueprintRecipeSnapshot;
import com.example.ieaeassembler.registry.ModItems;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.common.util.Constants;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.WeakHashMap;

/**
 * AE2 rv6 provider shell. Machine control is deliberately delegated to
 * AssemblerAccess and is not mixed into the network inventory implementation.
 */
public final class IEAssemblerInterfaceTile extends AENetworkInvTile
        implements ICraftingProvider, net.minecraft.util.ITickable {
    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("IEAEAssembler");
    private static final int PATTERN_SLOTS = 9;
    private static final String NBT_STATUS = "IEAEStatus";
    private static final String NBT_BUSY = "IEAEBusy";
    private static final String NBT_STATE = "IEAEState";
    private static final String NBT_MASTER = "IEAEMaster";
    private static final String NBT_RECIPE = "IEAERecipe";
    private static final String NBT_TIMER = "IEAETimer";
    private static final int TASK_TIMEOUT = 20 * 60 * 10;
    private static final Map<net.minecraft.world.World, Map<BlockPos, BlockPos>> MACHINE_LOCKS =
            new WeakHashMap<net.minecraft.world.World, Map<BlockPos, BlockPos>>();

    private final ItemStackHandler patternInventory = new ItemStackHandler(PATTERN_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            IEAssemblerInterfaceTile.this.markDirty();
            notifyPatternsChanged();
            if (getProxy() != null && getProxy().getNode() != null) {
                getProxy().getNode().updateState();
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isEncodedPattern(stack);
        }
    };

    private String status = "idle";
    private boolean busy;
    private AssemblerState state = AssemblerState.IDLE;
    private IEAssemblerAccess activeAccess;
    private String activeRecipeKey = "";
    private long masterPos = -1L;
    private boolean hasMasterPos;
    private int taskTicks;
    private int activeCrafts = 1;
    private long completedCrafts;
    private long startTick;
    private List<ItemStack> outputBefore = new java.util.ArrayList<ItemStack>();

    @Override
    public IItemHandler getInternalInventory() {
        return patternInventory;
    }

    @Override
    public DimensionalCoord getLocation() {
        return new DimensionalCoord(this);
    }

    @Override
    public AECableType getCableConnectionType(appeng.api.util.AEPartLocation side) {
        return AECableType.GLASS;
    }

    @Override
    public void onReady() {
        super.onReady();
        AENetworkProxy proxy = getProxy();
        proxy.setValidSides(EnumSet.allOf(EnumFacing.class));
        proxy.setFlags(GridFlags.REQUIRE_CHANNEL);
    }

    @Override
    public void update() {
        if (world == null || world.isRemote || !busy) {
            return;
        }
        taskTicks++;
        if (hasMasterPos && !world.isBlockLoaded(BlockPos.fromLong(masterPos))) {
            activeAccess = null;
            taskTicks--;
            return;
        }
        if (activeAccess == null && hasMasterPos) {
            TileEntity masterTile = world.getTileEntity(BlockPos.fromLong(masterPos));
            BlueprintCraftingRecipe recipe = findRecipe(activeRecipeKey);
            if (!(masterTile instanceof blusunrize.immersiveengineering.common.blocks.metal.TileEntityAutoWorkbench)
                    || recipe == null) {
                finishTask("recovery_target_missing");
                return;
            }
            activeAccess = IEAssemblerAccess.find(masterTile, recipe, activeRecipeKey);
            if (activeAccess == null || !activeAccess.getMasterPos().equals(BlockPos.fromLong(masterPos))
                    || !activeAccess.restoreTask(getPos())) {
                activeAccess = null;
                finishTask("recovery_state_missing");
                return;
            }
        }
        if (activeAccess == null || !activeAccess.isStructureValid()) {
            finishTask("assembler_unavailable");
            return;
        }
        if (!acquireMachineLock(activeAccess.getMasterPos())) {
            finishTask("machine_locked");
            return;
        }
        long progress = activeAccess.completedCrafts();
        if (progress != completedCrafts) {
            completedCrafts = progress;
            taskTicks = 0;
        }
        if (activeAccess.isTaskComplete()) {
            finishTask("complete");
        } else if (taskTicks > TASK_TIMEOUT && completedCrafts < activeCrafts) {
            finishTask("timeout");
        } else if (state == AssemblerState.WAIT_START && activeAccess.isRunning()) {
            state = AssemblerState.WAIT_FINISH;
            status = "running";
        }
        markDirty();
    }

    @Override
    public void onChangeInventory(IItemHandler handler, int slot,
                                  appeng.util.inv.InvOperation operation,
                                  ItemStack removed, ItemStack added) {
        markDirty();
        notifyPatternsChanged();
        if (getProxy() != null && getProxy().getNode() != null) {
            getProxy().getNode().updateState();
        }
    }

    @Override
    public void provideCrafting(ICraftingProviderHelper helper) {
        if (world == null || world.isRemote) {
            return;
        }
        for (int slot = 0; slot < patternInventory.getSlots(); slot++) {
            ItemStack stack = patternInventory.getStackInSlot(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof IEEncodedPatternItem)) {
                continue;
            }
            ICraftingPatternDetails details = ((IEEncodedPatternItem) stack.getItem())
                    .getPatternForItem(stack, world);
            if (details != null) {
                helper.addCraftingOption(this, details);
            }
        }
    }

    private void notifyPatternsChanged() {
        if (world == null || world.isRemote || getProxy() == null) {
            return;
        }
        try {
            getProxy().getGrid().postEvent(new appeng.api.networking.events.MENetworkCraftingPatternChange(
                    this, getProxy().getNode()));
        } catch (appeng.me.GridAccessException disconnected) {
            // AE enumerates providers when this node reconnects.
        }
    }

    @Override
    public boolean pushPattern(ICraftingPatternDetails details, InventoryCrafting table) {
        if (busy || details == null || !(details.getPattern().getItem() instanceof IEEncodedPatternItem)) {
            LOGGER.debug("pushPattern rejected before decode, busy={}, details={}", busy, details);
            return false;
        }
        ItemStack patternStack = details.getPattern();
        BlueprintRecipeSnapshot snapshot = PatternCodec.readSnapshot(patternStack);
        if (snapshot == null || world == null || world.isRemote) {
            return false;
        }
        BlueprintCraftingRecipe recipe = findRecipe(snapshot.getRecipeKey());
        if (recipe == null || !snapshot.getRecipeHash().equals(BlueprintRecipeFactory.snapshot(recipe).getRecipeHash())) {
            status = "recipe_changed";
            LOGGER.warn("pushPattern rejected recipe changed, key={}", snapshot.getRecipeKey());
            markDirty();
            return false;
        }
        if (table == null || table.getSizeInventory() != 9) {
            status = "invalid_crafting_grid";
            markDirty();
            return false;
        }
        snapshot = BlueprintRecipeFactory.snapshot(recipe);
        if (!BlueprintRecipeFactory.isSupported(recipe, snapshot)) {
            status = "unsupported_recipe";
            markDirty();
            return false;
        }
        NonNullList<ItemStack> requestedInputs = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) {
            requestedInputs.set(slot, table.getStackInSlot(slot).copy());
        }
        int requestedCrafts = calculateCrafts(snapshot, requestedInputs);
        List<ItemStack> inputs = requestedCrafts > 0
                ? allocateInputs(snapshot, requestedInputs, requestedCrafts) : null;
        if (requestedCrafts < 1 || inputs == null) {
            status = "invalid_crafting_inputs";
            LOGGER.warn("pushPattern rejected inputs, key={}, requested={}", snapshot.getRecipeKey(), requestedInputs);
            markDirty();
            return false;
        }
        IEAssemblerAccess access = IEAssemblerAccess.find(this, recipe, snapshot.getRecipeKey());
        if (access == null || !access.isStructureValid() || !access.isIdle()
                || !access.hasEnergy(Math.max(1, snapshot.getEnergyPerTick())) || !access.hasOutputSpace()) {
            status = "assembler_unavailable";
            LOGGER.warn("pushPattern rejected assembler unavailable, key={}, access={}, structure={}, idle={}, energy={}, output={}",
                    snapshot.getRecipeKey(), access != null, access != null && access.isStructureValid(),
                    access != null && access.isIdle(), access != null && access.hasEnergy(snapshot.getEnergyPerTick()),
                    access != null && access.hasOutputSpace());
            markDirty();
            return false;
        }
        if (!acquireMachineLock(access.getMasterPos())) {
            status = "machine_locked";
            markDirty();
            return false;
        }
        activeRecipeKey = snapshot.getRecipeKey();
        masterPos = access.getMasterPos().toLong();
        hasMasterPos = true;
        if (!access.switchBlueprint(BlueprintCraftingRecipe.getTypedBlueprint(recipe.blueprintCategory))
                || !access.selectRecipe(snapshot.getRecipeKey())) {
            access.rollbackBlueprint();
            releaseMachineLock(access.getMasterPos());
            activeRecipeKey = "";
            masterPos = -1L;
            hasMasterPos = false;
            status = "blueprint_or_recipe_rejected";
            markDirty();
            return false;
        }
        int expectedCrafts = requestedCrafts;
        outputBefore = access.snapshotOutputs();
        int inserted = access.insertInputs(inputs, expectedCrafts);
        if (inserted != inputs.size()) {
            access.rollbackBlueprint();
            releaseMachineLock(access.getMasterPos());
            activeRecipeKey = "";
            masterPos = -1L;
            hasMasterPos = false;
            status = "input_insert_failed";
            LOGGER.warn("pushPattern rejected input insertion, key={}, expectedStacks={}, inserted={}, crafts={}",
                    snapshot.getRecipeKey(), inputs.size(), inserted, expectedCrafts);
            markDirty();
            return false;
        }
        activeAccess = access;
        access.beginTask(requestedCrafts, getPos());
        activeCrafts = requestedCrafts;
        completedCrafts = 0;
        busy = true;
        state = AssemblerState.WAIT_START;
        taskTicks = 0;
        startTick = world.getTotalWorldTime();
        status = "queued";
        LOGGER.info("pushPattern queued, key={}, crafts={}, inputs={}", snapshot.getRecipeKey(), requestedCrafts, inputs);
        markDirty();
        return true;
    }

    @Override
    public boolean isBusy() {
        return busy;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        patternInventory.deserializeNBT(tag.getCompoundTag("Patterns"));
        status = tag.getString(NBT_STATUS);
        if (status == null || status.isEmpty()) {
            status = "idle";
        }
        busy = tag.getBoolean(NBT_BUSY);
        try {
            state = AssemblerState.valueOf(tag.getString(NBT_STATE));
        } catch (IllegalArgumentException ignored) {
            state = busy ? AssemblerState.WAIT_START : AssemblerState.IDLE;
        }
        masterPos = tag.getLong(NBT_MASTER);
        hasMasterPos = tag.getBoolean("IEAEHasMaster");
        activeRecipeKey = tag.getString(NBT_RECIPE);
        taskTicks = tag.getInteger(NBT_TIMER);
        activeCrafts = Math.max(1, tag.getInteger("IEAECrafts"));
        completedCrafts = Math.max(0, tag.getLong("IEAECompletedCrafts"));
        startTick = tag.getLong("IEAEStartTick");
        outputBefore = readStacks(tag.getTagList("IEAEOutputBefore", Constants.NBT.TAG_COMPOUND));
        activeAccess = null;
        if (hasMasterPos && world != null) {
            if (busy) {
                acquireMachineLock(BlockPos.fromLong(masterPos));
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Patterns", patternInventory.serializeNBT());
        tag.setString(NBT_STATUS, status);
        tag.setBoolean(NBT_BUSY, busy);
        tag.setString(NBT_STATE, state.name());
        tag.setLong(NBT_MASTER, masterPos);
        tag.setBoolean("IEAEHasMaster", hasMasterPos);
        tag.setString(NBT_RECIPE, activeRecipeKey);
        tag.setInteger(NBT_TIMER, taskTicks);
        tag.setInteger("IEAECrafts", activeCrafts);
        tag.setLong("IEAECompletedCrafts", completedCrafts);
        tag.setLong("IEAEStartTick", startTick);
        tag.setTag("IEAEOutputBefore", writeStacks(outputBefore));
        return tag;
    }

    private void finishTask(String result) {
        if (activeAccess != null) {
            activeAccess.rollbackBlueprint();
            activeAccess.stopTask();
        } else if (hasMasterPos && world != null && world.isBlockLoaded(BlockPos.fromLong(masterPos))) {
            TileEntity tile = world.getTileEntity(BlockPos.fromLong(masterPos));
            if (tile instanceof blusunrize.immersiveengineering.common.blocks.metal.TileEntityAutoWorkbench) {
                BlueprintCraftingRecipe recipe = findRecipe(activeRecipeKey);
                if (recipe != null) {
                    IEAssemblerAccess restored = IEAssemblerAccess.find(tile, recipe, activeRecipeKey);
                    if (restored != null) restored.rollbackBlueprint();
                }
            }
        }
        BlockPos lockedMaster = hasMasterPos ? BlockPos.fromLong(masterPos) : null;
        releaseMachineLock(lockedMaster);
        status = result;
        busy = false;
        state = AssemblerState.IDLE;
        activeAccess = null;
        activeRecipeKey = "";
        masterPos = -1L;
        hasMasterPos = false;
        taskTicks = 0;
        activeCrafts = 1;
        completedCrafts = 0;
        outputBefore.clear();
        markDirty();
        if (getProxy() != null && getProxy().getNode() != null) {
            getProxy().getNode().updateState();
        }
    }

    public boolean ownsTask(BlockPos master, String recipeKey) {
        return busy && hasMasterPos && master.toLong() == masterPos && activeRecipeKey.equals(recipeKey);
    }

    @Override
    public void onChunkUnload() {
        releaseMachineLock(hasMasterPos ? BlockPos.fromLong(masterPos) : null);
        activeAccess = null;
        super.onChunkUnload();
    }

    @Override
    public void invalidate() {
        if (world != null && !world.isRemote) {
            if (activeAccess != null) {
                activeAccess.stopTask();
            } else if (hasMasterPos && world.isBlockLoaded(BlockPos.fromLong(masterPos))) {
                TileEntity master = world.getTileEntity(BlockPos.fromLong(masterPos));
                if (master != null && master.getTileData().hasKey("IEAEOwner")
                        && master.getTileData().getLong("IEAEOwner") == getPos().toLong()) {
                    master.getTileData().removeTag("IEAEActiveRecipe");
                    master.getTileData().removeTag("IEAEOwner");
                    master.markDirty();
                }
            }
            releaseMachineLock(hasMasterPos ? BlockPos.fromLong(masterPos) : null);
        }
        super.invalidate();
    }

    private static int calculateCrafts(BlueprintRecipeSnapshot snapshot, List<ItemStack> supplied) {
        List<ItemStack> materials = new java.util.ArrayList<ItemStack>();
        for (ItemStack expected : snapshot.getInputs()) {
            ItemStack match = null;
            for (ItemStack material : materials) {
                if (net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(expected, material)) {
                    match = material;
                    break;
                }
            }
            if (match == null) {
                materials.add(expected.copy());
            } else {
                match.grow(expected.getCount());
            }
        }
        long[] required = new long[materials.size()];
        long[] totals = new long[materials.size()];
        for (int i = 0; i < materials.size(); i++) {
            required[i] = materials.get(i).getCount();
        }
        for (ItemStack stack : supplied) {
            if (stack.isEmpty()) {
                continue;
            }
            boolean expectedMaterial = false;
            for (int i = 0; i < materials.size(); i++) {
                if (net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(materials.get(i), stack)) {
                    totals[i] += stack.getCount();
                    expectedMaterial = true;
                    break;
                }
            }
            if (!expectedMaterial) {
                return 0;
            }
        }
        return com.example.ieaeassembler.recipe.BatchAmounts.crafts(required, totals);
    }

    private static List<ItemStack> allocateInputs(BlueprintRecipeSnapshot snapshot, List<ItemStack> supplied,
                                                   int crafts) {
        List<ItemStack> pool = new java.util.ArrayList<ItemStack>();
        for (ItemStack stack : supplied) {
            pool.add(stack.copy());
        }
        List<ItemStack> allocated = new java.util.ArrayList<ItemStack>();
        for (ItemStack expected : snapshot.getInputs()) {
            long amount = (long) expected.getCount() * crafts;
            if (amount > Integer.MAX_VALUE) {
                return null;
            }
            int needed = (int) amount;
            for (ItemStack stack : pool) {
                if (net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(expected, stack)) {
                    int taken = Math.min(needed, stack.getCount());
                    stack.shrink(taken);
                    needed -= taken;
                }
            }
            if (needed != 0) {
                return null;
            }
            ItemStack allocatedStack = expected.copy();
            allocatedStack.setCount((int) amount);
            allocated.add(allocatedStack);
        }
        for (ItemStack stack : pool) {
            if (!stack.isEmpty()) {
                return null;
            }
        }
        return allocated.isEmpty() ? null : allocated;
    }

    private static BlueprintCraftingRecipe findRecipe(String key) {
        for (String category : BlueprintCraftingRecipe.recipeList.keySet()) {
            for (BlueprintCraftingRecipe recipe : BlueprintCraftingRecipe.recipeList.get(category)) {
                if (key.equals(BlueprintRecipeFactory.snapshot(recipe).getRecipeKey())) {
                    return recipe;
                }
            }
        }
        return null;
    }

    private static NBTTagList writeStacks(List<ItemStack> stacks) {
        NBTTagList list = new NBTTagList();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                list.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
        }
        return list;
    }

    private static List<ItemStack> readStacks(NBTTagList list) {
        List<ItemStack> stacks = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < list.tagCount(); i++) {
            ItemStack stack = new ItemStack(list.getCompoundTagAt(i));
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    private boolean acquireMachineLock(BlockPos master) {
        if (world == null || master == null) {
            return false;
        }
        synchronized (MACHINE_LOCKS) {
            Map<BlockPos, BlockPos> locks = MACHINE_LOCKS.get(world);
            if (locks == null) {
                locks = new HashMap<BlockPos, BlockPos>();
                MACHINE_LOCKS.put(world, locks);
            }
            BlockPos owner = locks.get(master);
            if (owner != null && !owner.equals(getPos())) {
                return false;
            }
            locks.put(master.toImmutable(), getPos().toImmutable());
            return true;
        }
    }

    private void releaseMachineLock(BlockPos master) {
        if (world == null || master == null) {
            return;
        }
        synchronized (MACHINE_LOCKS) {
            Map<BlockPos, BlockPos> locks = MACHINE_LOCKS.get(world);
            if (locks != null && getPos().equals(locks.get(master))) {
                locks.remove(master);
                if (locks.isEmpty()) {
                    MACHINE_LOCKS.remove(world);
                }
            }
        }
    }

    private static boolean isEncodedPattern(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ModItems.ENCODED_PATTERN;
    }

    public String getStatus() {
        return status;
    }

    public boolean canConfigure(net.minecraft.entity.player.EntityPlayer player) {
        if (world == null || player.world != world || player.isSpectator() || !player.capabilities.allowEdit) {
            return false;
        }
        try {
            return getProxy().getSecurity().hasPermission(player, appeng.api.config.SecurityPermissions.BUILD);
        } catch (appeng.me.GridAccessException unavailable) {
            return false;
        }
    }
}
