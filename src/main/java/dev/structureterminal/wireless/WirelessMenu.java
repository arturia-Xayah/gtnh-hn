package dev.structureterminal.wireless;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import dev.structureterminal.net.TerminalNetwork;

public final class WirelessMenu extends Container {

    public static final int ID = 39, ROWS = 6;
    public final WirelessTile tile;
    private boolean teamPage;
    private String detail = "";
    private int endpointOffset;
    public static final int ENDPOINT_ROWS = 4;
    private int offset, ticks;
    private String error = "";
    private NBTTagCompound last;

    public WirelessMenu(WirelessTile tile) {
        this.tile = tile;
    }

    public static WirelessMenu at(World w, EntityPlayer p, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return null;
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof WirelessTile && (w.isRemote || ((WirelessTile) t).permitted(p))
            ? create((WirelessTile) t, p)
            : null;
    }

    private static WirelessMenu create(WirelessTile tile, EntityPlayer player) {
        WirelessMenu menu = new WirelessMenu(tile);
        menu.teamPage = player.getEntityData()
            .hasKey("hnWirelessTeamPage")
                ? player.getEntityData()
                    .getBoolean("hnWirelessTeamPage")
                : tile.domain.startsWith("t:");
        return menu;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return !p.isDead && !tile.isInvalid()
            && p.worldObj == tile.getWorldObj()
            && p.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5) <= 64
            && p.worldObj.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) == tile
            && (p.worldObj.isRemote || tile.permitted(p));
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (++ticks % 10 == 1) for (Object crafter : crafters)
            if (crafter instanceof EntityPlayerMP) send((EntityPlayerMP) crafter, false);
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        if (crafter instanceof EntityPlayerMP) send((EntityPlayerMP) crafter, true);
    }

    private void send(EntityPlayerMP p, boolean force) {
        if (!canInteractWith(p)) return;
        NBTTagCompound n = snapshot(p);
        if (force || !n.equals(last)) {
            TerminalNetwork.channel.sendTo(new TerminalNetwork.Reply(n), p);
            last = n;
        }
    }

    public NBTTagCompound snapshot(EntityPlayerMP p) {
        if (!canInteractWith(p)) return new NBTTagCompound();
        WirelessDirectory data = WirelessDirectory.get();
        String domain = teamPage ? WirelessTeams.team(p) : WirelessTeams.personal(p);
        List<WirelessDirectory.Channel> channels = data.list(domain);
        offset = Math.max(0, Math.min(offset, Math.max(0, channels.size() - ROWS)));
        NBTTagCompound n = new NBTTagCompound();
        n.setBoolean("wireless", true);
        n.setInteger("window", windowId);
        n.setBoolean("teamPage", teamPage);
        n.setBoolean(
            "hasTeam",
            !WirelessTeams.team(p)
                .isEmpty());
        n.setString("teamName", WirelessTeams.teamName(p));
        n.setInteger("offset", offset);
        n.setInteger("total", channels.size());
        NBTTagList rows = new NBTTagList();
        for (int i = offset; i < Math.min(channels.size(), offset + ROWS); i++) {
            WirelessDirectory.Channel c = channels.get(i);
            NBTTagCompound row = new NBTTagCompound();
            row.setString("id", c.id);
            row.setString("name", c.name);
            row.setInteger("inputs", c.inputCount());
            row.setInteger("outputs", c.outputCount());
            row.setInteger(
                "loaded",
                c.outputs()
                    .size());
            rows.appendTag(row);
        }
        n.setTag("rows", rows);
        writeDetails(n, data, domain);
        n.setString("current", tile.channel);
        n.setBoolean("input", tile.input);
        WirelessDirectory.Channel c = data.channel(tile.channel);
        n.setString("currentName", c == null ? "" : c.name);
        n.setBoolean("currentTeam", tile.domain.startsWith("t:"));
        n.setString("status", tile.status());
        n.setString("error", error);
        n.setLong("eu", tile.lastEU());
        return n;
    }

    private void writeDetails(NBTTagCompound n, WirelessDirectory data, String domain) {
        WirelessDirectory.Channel c = data.channel(detail);
        if (c == null || !c.domain.equals(domain)) {
            detail = "";
            return;
        }
        n.setString("detail", detail);
        n.setString("detailName", c.name);
        java.util.List<WirelessDirectory.Endpoint> endpoints = c.endpoints();
        endpointOffset = Math.max(0, Math.min(endpointOffset, Math.max(0, endpoints.size() - ENDPOINT_ROWS)));
        n.setInteger("endpointOffset", endpointOffset);
        n.setInteger("endpointTotal", endpoints.size());
        NBTTagList rows = new NBTTagList();
        long second = System.nanoTime() / 1_000_000_000L;
        for (int i = endpointOffset; i < Math.min(endpoints.size(), endpointOffset + ENDPOINT_ROWS); i++) {
            WirelessDirectory.Endpoint e = endpoints.get(i);
            NBTTagCompound row = new NBTTagCompound();
            row.setString("id", e.id);
            row.setInteger("dim", e.dim);
            row.setInteger("x", e.x);
            row.setInteger("y", e.y);
            row.setInteger("z", e.z);
            net.minecraft.world.World w = net.minecraftforge.common.DimensionManager.getWorld(e.dim);
            row.setString("world", w == null ? e.worldName : w.provider.getDimensionName());
            row.setBoolean("input", e.input);
            WirelessTile live = c.live.get(e.id);
            row.setString("status", live == null ? "unloaded" : live.status());
            for (int duration : new int[] { 5, 60, 3600, 86400 }) {
                double[] total = e.traffic.window(second, duration);
                row.setDouble("eu" + duration, total[0]);
                row.setDouble("amps" + duration, total[1] / (duration * 20.0));
            }
            rows.appendTag(row);
        }
        n.setTag("endpoints", rows);
    }

    public static void request(EntityPlayerMP p, NBTTagCompound n) {
        if (!(p.openContainer instanceof WirelessMenu)) return;
        WirelessMenu m = (WirelessMenu) p.openContainer;
        WirelessTile t = m.tile;
        if (n.getInteger("window") != m.windowId || !m.canInteractWith(p)) return;
        int action = n.getInteger("action");
        if (action == 0) {
            m.teamPage = n.getBoolean("teamPage");
            p.getEntityData()
                .setBoolean("hnWirelessTeamPage", m.teamPage);
            if (n.hasKey("endpointOffset")) m.endpointOffset = n.getInteger("endpointOffset");
            m.offset = n.getInteger("offset");
            m.error = "";
            m.send(p, true);
            return;
        }
        if (action == 7) {
            m.send(p, true);
            return;
        }
        if (action == 8 || action == 9) {
            WirelessDirectory.Channel selected = WirelessDirectory.get()
                .channel(n.getString("id"));
            String allowed = m.teamPage ? WirelessTeams.team(p) : WirelessTeams.personal(p);
            if (action == 8 && n.getString("id")
                .isEmpty()) m.detail = "";
            else {
                if (selected == null || !selected.domain.equals(allowed)) return;
                if (action == 8) {
                    m.detail = selected.id;
                    m.endpointOffset = 0;
                } else {
                    WirelessDirectory.Endpoint e = selected.endpoints.get(n.getString("endpoint"));
                    if (e == null || e.dim != p.dimension) return;
                    NBTTagCompound packet = new NBTTagCompound();
                    packet.setBoolean("patternHighlight", true);
                    packet.setString("product", selected.name);
                    NBTTagCompound pos = new NBTTagCompound();
                    pos.setInteger("dim", e.dim);
                    pos.setInteger("x", e.x);
                    pos.setInteger("y", e.y);
                    pos.setInteger("z", e.z);
                    pos.setString("world", p.worldObj.provider.getDimensionName());
                    NBTTagList points = new NBTTagList();
                    points.appendTag(pos);
                    packet.setTag("points", points);
                    TerminalNetwork.channel.sendTo(new TerminalNetwork.Reply(packet), p);
                    // Close only after the queued request has been authorized; closing on the client
                    // first invalidates openContainer before BuildService processes the request.
                    p.closeScreen();
                    return;
                }
            }
            m.send(p, true);
            return;
        }
        if (!p.capabilities.allowEdit || !p.worldObj.canMineBlock(p, t.xCoord, t.yCoord, t.zCoord)
            || !p.canPlayerEdit(t.xCoord, t.yCoord, t.zCoord, t.front.ordinal(), p.getHeldItem())) return;
        m.error = "";
        WirelessDirectory data = WirelessDirectory.get();
        String domain = m.teamPage ? WirelessTeams.team(p) : WirelessTeams.personal(p);
        WirelessDirectory.Channel c = data.channel(n.getString("id"));
        try {
            if (action == 1) t.mode(n.getBoolean("input"));
            else if (action == 6) {
                t.leave();
                t.owner = p.getUniqueID()
                    .toString();
                t.markDirty();
            } else {
                if (domain.isEmpty()) throw new IllegalArgumentException("noTeam");
                if (action == 2) {
                    c = data.create(domain, n.getString("name"));
                    m.offset = Math.max(
                        0,
                        data.list(domain)
                            .indexOf(c) - ROWS
                            + 1);
                } else {
                    if (c == null || !c.domain.equals(domain)) throw new IllegalArgumentException("permission");
                    if (action == 3) data.rename(c, n.getString("name"));
                    else if (action == 4) data.delete(c);
                    else if (action == 5) t.join(c);
                }
            }
        } catch (IllegalArgumentException failure) {
            m.error = failure.getMessage();
        }
        m.send(p, true);
    }
}
