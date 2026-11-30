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
            ? new WirelessMenu((WirelessTile) t)
            : null;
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
        n.setString("current", tile.channel);
        n.setBoolean("input", tile.input);
        WirelessDirectory.Channel c = data.channel(tile.channel);
        n.setString("currentName", c == null ? "" : c.name);
        n.setBoolean("currentTeam", tile.domain.startsWith("t:"));
        n.setString("status", tile.status());
        n.setString("error", error);
        n.setLong("eu", tile.lastEU());
        if (force || !n.equals(last)) {
            TerminalNetwork.channel.sendTo(new TerminalNetwork.Reply(n), p);
            last = n;
        }
    }

    public static void request(EntityPlayerMP p, NBTTagCompound n) {
        if (!(p.openContainer instanceof WirelessMenu)) return;
        WirelessMenu m = (WirelessMenu) p.openContainer;
        WirelessTile t = m.tile;
        if (n.getInteger("window") != m.windowId || !m.canInteractWith(p)) return;
        int action = n.getInteger("action");
        if (action == 0) {
            m.teamPage = n.getBoolean("teamPage");
            m.offset = n.getInteger("offset");
            m.error = "";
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
