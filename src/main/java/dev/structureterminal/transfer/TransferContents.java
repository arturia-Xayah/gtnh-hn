package dev.structureterminal.transfer;

import java.math.BigInteger;
import java.util.function.LongFunction;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import appeng.api.config.Actionable;
import appeng.api.config.SecurityPermissions;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.security.ISecurityGrid;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.api.storage.data.IItemList;
import appeng.items.AEBaseInfiniteCell;
import appeng.me.helpers.IGridProxyable;
import appeng.tile.storage.TileChest;
import appeng.util.IterationCounter;
import appeng.util.Platform;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import dev.aeoptimizer.mixin.TransferCompressedInputAccess;
import dev.structureterminal.output.MixedOutputBus;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicTank;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusCompressed;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInputDebug;
import gregtech.api.metatileentity.implementations.MTEHatchMultiInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBusCompressed;
import gregtech.api.metatileentity.implementations.MTEHatchVoid;
import gregtech.api.metatileentity.implementations.MTEHatchVoidBus;
import gregtech.common.inventory.AEInventory;
import gregtech.common.tileentities.machines.MTEHatchCraftingInputME;
import gregtech.common.tileentities.machines.MTEHatchCraftingInputSlave;
import gregtech.common.tileentities.machines.MTEHatchInputBusME;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import gregtech.common.tileentities.machines.MTEHatchPatternProvider;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputBusME;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputME;
import gregtech.common.tileentities.machines.outputme.base.MTEHatchOutputMEBase;
import gregtech.common.tileentities.storage.MTEDigitalChestBase;
import gregtech.common.tileentities.storage.MTEDigitalTankBase;

@SuppressWarnings({ "unchecked", "rawtypes" })
public final class TransferContents {

    private final NBTTagCompound tag;
    private final IEnergyGrid energy;
    private final IStorageGrid storage;
    private final TransferSource source;
    private BigInteger items = BigInteger.ZERO, fluids = BigInteger.ZERO, other = BigInteger.ZERO;
    private boolean partial;
    private boolean pendingBlocked;

    private TransferContents(TileEntity tile, EntityPlayer player, NBTTagCompound tag, IGrid grid) {
        source = new TransferSource(player, tile);
        this.tag = tag;
        energy = grid.getCache(IEnergyGrid.class);
        storage = grid.getCache(IStorageGrid.class);
    }

    static boolean supports(TileEntity tile) {
        if (tile instanceof TileChest) return true;
        if (!(tile instanceof BaseMetaTileEntity)) return false;
        IMetaTileEntity m = ((BaseMetaTileEntity) tile).getMetaTileEntity();
        if (m instanceof MTEHatchInputBusDebug || m instanceof MTEHatchInputDebug
            || m instanceof MTEHatchVoid
            || m instanceof MTEHatchVoidBus
            || m instanceof MTEHatchPatternProvider
            || m instanceof MTEHatchCraftingInputSlave) return false;
        return m instanceof MTEHatchInput || m instanceof MTEHatchOutput
            || m instanceof MTEHatchInputBus
            || m instanceof MTEHatchOutputBus
            || m instanceof MTEDigitalChestBase
            || m instanceof MTEDigitalTankBase;
    }

    static void run(TileEntity tile, EntityPlayer player, NBTTagCompound tag, IGrid grid) {
        if (!((IInventory) tile).isUseableByPlayer(player)) {
            TransferTool.say(player, "denied");
            return;
        }
        IMetaTileEntity m = tile instanceof BaseMetaTileEntity ? ((BaseMetaTileEntity) tile).getMetaTileEntity() : null;
        IGridNode node = tile instanceof TileChest
            ? ((appeng.api.networking.security.IActionHost) tile).getActionableNode()
            : m instanceof IGridProxyable ? ((IGridProxyable) m).getProxy()
                .getNode() : null;
        if (node != null && node.getGrid() != null
            && !((ISecurityGrid) node.getGrid()
                .getCache(ISecurityGrid.class)).hasPermission(player, SecurityPermissions.EXTRACT)) {
            TransferTool.say(player, "denied");
            return;
        }
        TransferContents t = new TransferContents(tile, player, tag, grid);
        if (tile instanceof TileChest) {

            // Prime the chest's own live monitor. Its input slot and the installed cell are distinct.
            ItemStack cell = ((IInventory) tile).getStackInSlot(1);
            if (cell != null && !(cell.getItem() instanceof AEBaseInfiniteCell)) {
                ((appeng.api.implementations.tiles.IChestOrDrive) tile).getCellStatus(0);
                for (IAEStackType<?> type : AEStackTypeRegistry.getAllTypes()) {
                    IMEInventory inv = ((appeng.api.storage.IStorageMonitorable) tile).getMEMonitor(type);
                    if (inv != null) {
                        t.source.chestCell = inv;
                        t.inventory(inv);
                    }
                }
            }
            t.slot((IInventory) tile, 0);
        } else t.gt(m);
        t.flush();
        TransferTool.say(player, t.partial || tag.hasKey("Pending") ? "partial" : "done", t.items, t.fluids, t.other);
        if (tag.hasKey("Pending")) TransferTool.say(player, "pending");
    }

    private void gt(IMetaTileEntity m) {
        if (m instanceof MTEHatchOutputBusME) {
            provider(((MTEHatchOutputBusME) m).getProvider());
            if (m instanceof MixedOutputBus) provider(((MixedOutputBus) m).fluids);
        } else if (m instanceof MTEHatchOutputME) {
            provider(((MTEHatchOutputME) m).getProvider());
        } else if (m instanceof MTEHatchInputBusCompressed) {
            MTEHatchInputBusCompressed bus = (MTEHatchInputBusCompressed) m;
            AEInventory inv = ((TransferCompressedInputAccess) bus).hn$realInventory();
            for (int i = 0; i < bus.slotCount; i++) {
                final int slot = i;
                move(inv.getAEStackInSlot(slot), count -> inv.extractAEItem(slot, count, false, true));
            }
        } else if (m instanceof MTEHatchOutputBusCompressed) {
            inventory((MTEHatchOutputBusCompressed) m);
        } else if (m instanceof MTEDigitalChestBase) {
            inventory((MTEDigitalChestBase) m);
            slot(m, 0);
        } else if (m instanceof MTEHatchInputBusME) {
            slot(m, ((MTEHatchInputBusME) m).getManualSlot());
        } else if (m instanceof MTEHatchCraftingInputME) {
            MTEHatchCraftingInputME crafting = (MTEHatchCraftingInputME) m;
            crafting.inventories()
                .forEachRemaining(buffer -> {
                    for (ItemStack s : buffer.getItemInputs())
                        move(AEItemStack.create(s), n -> AEItemStack.create(s.splitStack((int) n)));
                    for (FluidStack s : buffer.getFluidInputs()) move(AEFluidStack.create(s), n -> {
                        FluidStack taken = s.copy();
                        taken.amount = (int) n;
                        s.amount -= taken.amount;
                        return AEFluidStack.create(taken);
                    });
                });
            for (int i = MTEHatchCraftingInputME.SLOT_MANUAL_START; i < m.getSizeInventory(); i++) slot(m, i);
        } else if (!(m instanceof MTEHatchInputME)) {
            if (m instanceof MTEHatchInput || m instanceof MTEHatchOutput || m instanceof MTEDigitalTankBase) {
                MTEBasicTank tank = (MTEBasicTank) m;
                if (tank instanceof MTEHatchMultiInput) {
                    for (FluidTankInfo info : tank.getTankInfo(ForgeDirection.UNKNOWN)) {
                        if (info.fluid != null) move(
                            AEFluidStack.create(info.fluid),
                            n -> AEFluidStack.create(tank.drain(ForgeDirection.UNKNOWN, info.fluid, (int) n, true)));
                    }
                } else move(
                    AEFluidStack.create(tank.drain(Integer.MAX_VALUE, false)),
                    n -> AEFluidStack.create(tank.drain((int) n, true)));
            }
            for (int i = 0; i < m.getSizeInventory(); i++) if (m.isValidSlot(i)) slot(m, i);
        }
    }

    private <T extends IAEStack<T>> void provider(MTEHatchOutputMEBase<T> p) {
        OutputContents<T> local = (OutputContents<T>) p;
        for (T key : p.getCacheList()) move(
            key,
            n -> local.hn$removeCached(
                key.copy()
                    .setStackSize(n)));
        IMEInventory<T> cell = local.hn$localCell();
        if (cell != null) inventory(cell);
    }

    private <T extends IAEStack<T>> void inventory(IMEInventory<T> inv) {
        IItemList<T> snapshot = inv
            .getAvailableItems(((IAEStackType<T>) inv.getStackType()).createList(), IterationCounter.fetchNewId());
        for (T key : snapshot) move(
            key,
            n -> inv.extractItems(
                key.copy()
                    .setStackSize(n),
                Actionable.MODULATE,
                source));
    }

    private void slot(IInventory inv, int slot) {
        ItemStack stack = inv.getStackInSlot(slot);
        if (stack == null || stack.stackSize <= 0) return;
        move(AEItemStack.create(stack), n -> {
            ItemStack current = inv.getStackInSlot(slot);
            if (current == null || !AEItemStack.create(stack)
                .isSameType(current)) return null;
            int size = (int) Math.min(n, current.stackSize);
            ItemStack taken = current.copy();
            int before = current.stackSize;
            ItemStack left = current.copy();
            left.stackSize -= size;
            inv.setInventorySlotContents(slot, left.stackSize > 0 ? left : null);
            ItemStack after = inv.getStackInSlot(slot);
            if (after != null && !AEItemStack.create(taken)
                .isSameType(after)) return null;
            taken.stackSize = Math.min(size, before - (after == null ? 0 : after.stackSize));
            return taken.stackSize > 0 ? AEItemStack.create(taken) : null;
        });
    }

    // Simulate before extraction. If a receiver changes between simulation and commit, retain the
    // one real remainder on this tool across saves, and retry it before extracting anything else.
    private void move(IAEStack<?> key, LongFunction<? extends IAEStack<?>> extract) {
        if (key == null || key.getStackSize() <= 0 || !flush()) return;
        long offered = key.getStackSize();
        IAEStack<?> rest = insert(key, Actionable.SIMULATE);
        long room = offered - (rest == null ? 0 : rest.getStackSize());
        if (room < offered) partial = true;
        if (room <= 0) return;
        IAEStack<?> taken = extract.apply(room);
        if (taken == null || taken.getStackSize() < room) partial = true;
        if (taken == null || taken.getStackSize() <= 0) return;
        source.tile.markDirty();
        tag.setTag("Pending", taken.toNBTGeneric());
        source.player.inventory.markDirty();
        flush();
    }

    private IAEStack<?> insert(IAEStack<?> stack, Actionable mode) {
        IMEInventory target = storage.getMEMonitor(stack.getStackType());
        return target == null ? stack : Platform.poweredInsert(energy, target, stack.copy(), source, mode);
    }

    private boolean flush() {
        if (!tag.hasKey("Pending")) return true;
        if (pendingBlocked) return false;
        IAEStack<?> stack = IAEStack.fromNBTGeneric(tag.getCompoundTag("Pending"));
        if (stack == null) {
            pendingBlocked = true;
            return false;
        }
        IAEStack<?> rest = insert(stack, Actionable.MODULATE);
        BigInteger moved = BigInteger.valueOf(stack.getStackSize() - (rest == null ? 0 : rest.getStackSize()));
        if (stack.isItem()) items = items.add(moved);
        else if (stack.isFluid()) fluids = fluids.add(moved);
        else other = other.add(moved);
        if (rest == null || rest.getStackSize() == 0) tag.removeTag("Pending");
        else tag.setTag("Pending", rest.toNBTGeneric());
        source.player.inventory.markDirty();
        pendingBlocked = tag.hasKey("Pending");
        return !pendingBlocked;
    }
}
