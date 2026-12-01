package dev.structureterminal.debug;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.tileentity.IEnergyConnected;

/** Ordinary GT EU load: consumed immediately, never stored or emitted. */
public final class PowerDebugTile extends TileEntity implements IEnergyConnected {

    public ForgeDirection front = ForgeDirection.NORTH;
    public boolean enabled;
    public final PowerHistory history = new PowerHistory();
    private long snapshotTick = Long.MIN_VALUE;
    private NBTTagCompound cached;

    @Override
    public void updateEntity() {
        if (!worldObj.isRemote) history.touch(worldObj.getTotalWorldTime());
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        if (worldObj == null || worldObj.isRemote
            || isInvalid()
            || !enabled
            || !inputEnergyFrom(side)
            || voltage <= 0
            || amperage <= 0) return 0;
        history.record(worldObj.getTotalWorldTime(), voltage, amperage);
        return amperage;
    }

    // Keep the physical input connected while disabled; acceptance is gated above.
    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return side != null && side != ForgeDirection.UNKNOWN && side == front;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public byte getColorization() {
        return -1;
    }

    @Override
    public byte setColorization(byte color) {
        return -1;
    }

    public void enabled(boolean value) {
        enabled = value;
        changed();
    }

    public void face(ForgeDirection value) {
        if (value == null || value == ForgeDirection.UNKNOWN) return;
        front = value;
        changed();
    }

    public void reset() {
        history.clear(worldObj.getTotalWorldTime());
        cached = null;
    }

    private void changed() {
        cached = null;
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        }
    }

    public NBTTagCompound snapshot() {
        long now = worldObj.getTotalWorldTime();
        if (cached != null && snapshotTick == Math.floorDiv(now, 20)) return (NBTTagCompound) cached.copy();
        NBTTagCompound n = new NBTTagCompound();
        n.setBoolean("powerDebug", true);
        n.setBoolean("enabled", enabled);
        n.setInteger("face", front.ordinal());
        NBTTagList rows = new NBTTagList();
        for (int duration : new int[] { 20, 100, 1200, 6000, 72000, 1728000 }) {
            PowerHistory.Window w = history.window(now, duration);
            NBTTagCompound row = new NBTTagCompound();
            row.setString("amps", w.current());
            row.setString("voltage", w.voltage());
            row.setString("power", w.power());
            PowerDisplay.Equivalent equivalent = PowerDisplay.equivalent(w.eu, w.amps, GTValues.V, 14);
            if (equivalent != null) {
                row.setInteger("tier", equivalent.tier);
                row.setString("equivalentAmps", equivalent.amps);
            }
            row.setInteger("ticks", w.ticks);
            row.setInteger("resolution", w.resolution);
            row.setLong("sampleEnd", w.endTick);
            rows.appendTag(row);
        }
        n.setTag("rows", rows);
        n.setString("total", PowerHistory.format(history.totalEU()));
        cached = n;
        snapshotTick = Math.floorDiv(now, 20);
        return (NBTTagCompound) n.copy();
    }

    @Override
    public void onChunkUnload() {
        if (worldObj != null && !worldObj.isRemote) reset();
        super.onChunkUnload();
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        n.setBoolean("enabled", enabled);
        n.setByte("front", (byte) front.ordinal());
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        super.readFromNBT(n);
        enabled = n.getBoolean("enabled");
        int side = n.getByte("front");
        front = side >= 0 && side < 6 ? ForgeDirection.getOrientation(side) : ForgeDirection.NORTH;
        cached = null;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound n = new NBTTagCompound();
        writeToNBT(n);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, n);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }
}
