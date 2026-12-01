package dev.structureterminal.debug;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import dev.structureterminal.net.TerminalNetwork;

public final class PowerDebugMenu extends Container {

    public static final int ID = 40;
    public final PowerDebugTile tile;
    private int ticks;

    public PowerDebugMenu(PowerDebugTile tile) {
        this.tile = tile;
    }

    public static PowerDebugMenu at(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return null;
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof PowerDebugTile ? new PowerDebugMenu((PowerDebugTile) t) : null;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return !p.isDead && !tile.isInvalid()
            && p.worldObj == tile.getWorldObj()
            && p.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5) <= 64
            && p.worldObj.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) == tile;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (++ticks % 20 == 1) for (Object p : crafters) if (p instanceof EntityPlayerMP) send((EntityPlayerMP) p);
    }

    @Override
    public void addCraftingToCrafters(ICrafting p) {
        super.addCraftingToCrafters(p);
        if (p instanceof EntityPlayerMP) send((EntityPlayerMP) p);
    }

    private void send(EntityPlayerMP p) {
        if (!canInteractWith(p)) return;
        NBTTagCompound n = tile.snapshot();
        n.setInteger("window", windowId);
        TerminalNetwork.channel.sendTo(new TerminalNetwork.Reply(n), p);
    }

    public static void request(EntityPlayerMP p, NBTTagCompound n) {
        if (!(p.openContainer instanceof PowerDebugMenu)) return;
        PowerDebugMenu m = (PowerDebugMenu) p.openContainer;
        if (m.apply(p, n)) m.send(p);
    }

    /** Shared server validation for all GUI actions. */
    public boolean apply(EntityPlayerMP p, NBTTagCompound n) {
        if (p.openContainer != this || n.getInteger("window") != windowId || !canInteractWith(p)) return false;
        int action = n.getInteger("action");
        if (action == 0) return true;
        if (!p.capabilities.allowEdit || !p.worldObj.canMineBlock(p, tile.xCoord, tile.yCoord, tile.zCoord)
            || !p.canPlayerEdit(tile.xCoord, tile.yCoord, tile.zCoord, tile.front.ordinal(), p.getHeldItem()))
            return false;
        if (action == 1) tile.enabled(n.getBoolean("enabled"));
        else if (action == 2) tile.reset();
        else if (action == 3) {
            int side = n.getInteger("face");
            if (side < 0 || side >= 6) return false;
            tile.face(ForgeDirection.getOrientation(side));
        } else return false;
        return true;
    }
}
