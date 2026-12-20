package dev.structureterminal.wireless;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import appeng.core.AEConfig;
import appeng.util.target.TileTargetCache;
import gregtech.api.interfaces.tileentity.IEnergyConnected;

/** Direct synchronous GT EU forwarding, independent of AE grids and their boot state. */
public final class WirelessTile extends TileEntity implements IEnergyConnected {

    private static final ThreadLocal<Set<WirelessTile>> TRANSFERRING = ThreadLocal.withInitial(HashSet::new);
    public String endpoint = UUID.randomUUID()
        .toString();
    public String owner = "", domain = "", channel = "";
    public boolean input = true;
    public ForgeDirection front = ForgeDirection.NORTH;
    private boolean attached;
    private WirelessDirectory directory;
    private final TileTargetCache targetCache = new TileTargetCache();
    private long meterTick = Long.MIN_VALUE, meterEU;

    private WirelessDirectory directory() {
        if (directory == null) directory = WirelessDirectory.get();
        return directory;
    }

    private void attach() {
        if (!attached && worldObj != null && !worldObj.isRemote) {
            directory().attach(this);
            attached = true;
        }
    }

    @Override
    public void updateEntity() {
        attach();
    }

    public boolean permitted(EntityPlayer player) {
        return domain.isEmpty() ? owner.equals(
            player.getUniqueID()
                .toString())
            : WirelessTeams.allowed(player, domain);
    }

    public void join(WirelessDirectory.Channel c) {
        if (channel.equals(c.id) && domain.equals(c.domain)) return;
        leave();
        domain = c.domain;
        channel = c.id;
        attached = false;
        attach();
        changed();
    }

    public void leave() {
        directory().detach(this, true);
        channel = "";
        domain = "";
        attached = false;
        changed();
    }

    public void mode(boolean value) {
        if (input == value) return;
        input = value;
        attached = false;
        attach();
        changed();
    }

    public void face(ForgeDirection side) {
        if (side == null || side == ForgeDirection.UNKNOWN) return;
        front = side;
        changed();
    }

    private void changed() {
        markDirty();
        targetCache.markStale();
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        }
    }

    public void neighborChanged() {
        targetCache.markStale();
    }

    private boolean live() {
        return worldObj != null && !worldObj.isRemote
            && !isInvalid()
            && worldObj.blockExists(xCoord, yCoord, zCoord)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    public String status() {
        attach();
        if (channel.isEmpty()) return "unassigned";
        WirelessDirectory.Channel c = directory().channel(channel);
        if (c == null || !c.domain.equals(domain)) return "deleted";
        if (!WirelessTeams.active(domain)) return "teamGone";
        WirelessDirectory.Endpoint e = c.endpoints.get(endpoint);
        if (e == null || !e.at(this) || c.live.get(endpoint) != this) return "identity";
        if (input && !endpoint.equals(c.winner)) return "conflict";
        if (c.winner.isEmpty()) return "noInput";
        WirelessTile source = c.live.get(c.winner);
        if (source == null || !source.live()) return "offline";
        if (c.outputs()
            .isEmpty()) return "noOutput";
        if (!input) {
            appeng.util.target.TileTarget target = targetCache.get(this, front);
            TileEntity receiver = target == null ? null : target.tile();
            if (!(receiver instanceof IEnergyConnected)) return "noReceiver";
            if (!accepts(receiver, front.getOpposite())) return "receiverFace";
        }
        return "connected";
    }

    public NBTTagCompound information(EntityPlayer player) {
        NBTTagCompound n = new NBTTagCompound();
        WirelessDirectory.Channel c = directory().channel(channel);
        boolean allowed = permitted(player);
        n.setBoolean("permitted", allowed);
        n.setBoolean("input", input);
        n.setString("name", allowed && c != null ? c.name : "—");
        n.setString("scope", domain.startsWith("t:") ? "team" : "private");
        n.setString("status", status());
        n.setLong("eu", lastEU());
        n.setInteger("front", front.ordinal());
        return n;
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        if (worldObj == null || worldObj.isRemote || !inputEnergyFrom(side) || voltage <= 0 || amperage <= 0 || !live())
            return 0;
        attach();
        WirelessDirectory.Channel c = directory().channel(channel);
        if (c == null || !c.domain.equals(domain)
            || !endpoint.equals(c.winner)
            || c.live.get(endpoint) != this
            || !WirelessTeams.active(domain)) return 0;
        Set<WirelessTile> path = TRANSFERRING.get();
        if (path.size() >= 64 || !path.add(this)) return 0;
        try {
            long outputVoltage = (long) (voltage * (1 - AEConfig.TUNNEL_POWER_LOSS));
            if (outputVoltage <= 0) return 0;
            long remaining = amperage;
            for (WirelessTile output : c.outputs()) {
                long accepted = output.deliver(c, outputVoltage, remaining);
                remaining -= accepted;
                if (remaining == 0) break;
            }
            long used = amperage - remaining;
            record(outputVoltage, used);
            return used;
        } finally {
            path.remove(this);
            if (path.isEmpty()) TRANSFERRING.remove();
        }
    }

    private long deliver(WirelessDirectory.Channel expected, long voltage, long amps) {
        if (input || !live() || !channel.equals(expected.id) || !domain.equals(expected.domain)) return 0;
        appeng.util.target.TileTarget target = targetCache.get(this, front);
        TileEntity tile = target == null ? null : target.tile();
        if (!(tile instanceof IEnergyConnected)) return 0;
        IEnergyConnected sink = (IEnergyConnected) tile;
        ForgeDirection side = front.getOpposite();
        if (!accepts(tile, side)) return 0;
        long accepted = sink.injectEnergyUnits(side, voltage, amps);
        // A broken third-party sink must not cause negative accounting or overdraw upstream.
        accepted = Math.max(0, Math.min(amps, accepted));
        record(voltage, accepted);
        return accepted;
    }

    private static boolean accepts(TileEntity tile, ForgeDirection side) {
        // GT pipes deliberately return false from inputEnergyFrom; their cable connection and cover own acceptance.
        if (tile instanceof gregtech.api.metatileentity.BaseMetaPipeEntity) {
            gregtech.api.metatileentity.BaseMetaPipeEntity pipe = (gregtech.api.metatileentity.BaseMetaPipeEntity) tile;
            return pipe.getMetaTileEntity() instanceof gregtech.api.metatileentity.implementations.MTECable
                && ((gregtech.api.metatileentity.implementations.MTECable) pipe.getMetaTileEntity())
                    .isConnectedAtSide(side)
                && pipe.getCoverAtSide(side)
                    .letsEnergyIn();
        }
        return tile instanceof IEnergyConnected && ((IEnergyConnected) tile).inputEnergyFrom(side);
    }

    private void record(long voltage, long amps) {
        if (amps <= 0) return;
        WirelessDirectory.Channel c = directory().channel(channel);
        WirelessDirectory.Endpoint e = c == null ? null : c.endpoints.get(endpoint);
        if (e != null && e.at(this) && c.live.get(endpoint) == this)
            e.traffic.record(System.nanoTime() / 1_000_000_000L, voltage, amps);
        long tick = worldObj.getTotalWorldTime();
        if (tick != meterTick) {
            meterTick = tick;
            meterEU = 0;
        }
        long amount = amps > Long.MAX_VALUE / voltage ? Long.MAX_VALUE : amps * voltage;
        meterEU = Long.MAX_VALUE - meterEU < amount ? Long.MAX_VALUE : meterEU + amount;
    }

    public long lastEU() {
        return worldObj.getTotalWorldTime() - meterTick >= 0 && worldObj.getTotalWorldTime() - meterTick <= 1 ? meterEU
            : 0;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return input && side == front;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return !input && side == front;
    }

    @Override
    public byte getColorization() {
        return -1;
    }

    @Override
    public byte setColorization(byte color) {
        return -1;
    }

    @Override
    public void invalidate() {
        if (directory != null && worldObj != null && !worldObj.isRemote) directory.detach(this, false);
        attached = false;
        targetCache.markStale();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        if (directory != null && worldObj != null && !worldObj.isRemote) directory.detach(this, false);
        attached = false;
        targetCache.markStale();
        super.onChunkUnload();
    }

    @Override
    public void validate() {
        super.validate();
        attached = false;
        targetCache.markStale();
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        n.setString("endpoint", endpoint);
        n.setString("owner", owner);
        n.setString("domain", domain);
        n.setString("channel", channel);
        n.setBoolean("input", input);
        n.setInteger("front", front.ordinal());
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        super.readFromNBT(n);
        if (!n.getString("endpoint")
            .isEmpty()) endpoint = n.getString("endpoint");
        owner = n.getString("owner");
        domain = n.getString("domain");
        channel = n.getString("channel");
        input = !n.hasKey("input") || n.getBoolean("input");
        int side = n.getInteger("front");
        front = ForgeDirection.getOrientation(side >= 0 && side < 6 ? side : 2);
        attached = false;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound n = new NBTTagCompound();
        n.setBoolean("input", input);
        n.setInteger("front", front.ordinal());
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, n);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        NBTTagCompound n = packet.func_148857_g();
        input = n.getBoolean("input");
        front = ForgeDirection.getOrientation(n.getInteger("front"));
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }
}
