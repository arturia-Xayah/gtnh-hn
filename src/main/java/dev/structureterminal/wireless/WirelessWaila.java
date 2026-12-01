package dev.structureterminal.wireless;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/** Loaded through WAILA's optional IMC registration callback only. */
public final class WirelessWaila implements IWailaDataProvider {

    public static void register(IWailaRegistrar registrar) {
        WirelessWaila provider = new WirelessWaila();
        registrar.registerBodyProvider(provider, WirelessTile.class);
        registrar.registerNBTProvider(provider, WirelessTile.class);
    }

    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (tile instanceof WirelessTile) tag.setTag("hnWirelessInfo", ((WirelessTile) tile).information(player));
        return tag;
    }

    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    public List<String> getWailaHead(ItemStack stack, List<String> lines, IWailaDataAccessor a, IWailaConfigHandler c) {
        return lines;
    }

    public List<String> getWailaTail(ItemStack stack, List<String> lines, IWailaDataAccessor a, IWailaConfigHandler c) {
        return lines;
    }

    public List<String> getWailaBody(ItemStack stack, List<String> lines, IWailaDataAccessor a, IWailaConfigHandler c) {
        NBTTagCompound info = a.getNBTData()
            .getCompoundTag("hnWirelessInfo");
        if (!info.hasKey("status")) return lines;
        lines.add(tr(info.getBoolean("input") ? "input" : "output") + " · " + tr(info.getString("scope")));
        lines.add(
            tr("current") + ": " + (info.getBoolean("permitted") ? info.getString("name") : tr("error.permission")));
        lines.add(tr("status." + info.getString("status")));
        lines.add(tr("throughput") + ": " + info.getLong("eu") + " EU/t");
        return lines;
    }

    private static String tr(String key) {
        return StatCollector.translateToLocal("wireless." + key);
    }
}
