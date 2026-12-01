package dev.structureterminal;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

public class CommonProxy implements cpw.mods.fml.common.network.IGuiHandler {

    public Object getServerGuiElement(int id, EntityPlayer player, net.minecraft.world.World world, int x, int y,
        int z) {
        if (id == 50) return dev.aeoptimizer.OrderOptimizer.proxy.getServerGuiElement(0, player, world, x, y, z);
        if (id >= 60 && id <= 62)
            return dev.aestoragevault.VaultMod.proxy.getServerGuiElement(id - 60, player, world, x, y, z);
        if (id == dev.structureterminal.debug.PowerDebugMenu.ID)
            return dev.structureterminal.debug.PowerDebugMenu.at(world, x, y, z);
        if (id == dev.structureterminal.wireless.WirelessMenu.ID)
            return dev.structureterminal.wireless.WirelessMenu.at(world, player, x, y, z);
        if (id == dev.structureterminal.projection.ProjectorMenu.ID)
            return dev.structureterminal.projection.ProjectorMenu.at(world, x, y, z);
        if (id == 37 && cpw.mods.fml.common.Loader.isModLoaded("BuildCraft|Builders"))
            return dev.structureterminal.bc.RangeContainer.at(player, world, x, y, z);
        return id == dev.structureterminal.pattern.IntegratedPattern.GUI
            && dev.structureterminal.pattern.IntegratedPatternContainer.canOpen(player, x)
                ? new dev.structureterminal.pattern.IntegratedPatternContainer(player, x)
                : null;
    }

    public Object getClientGuiElement(int id, EntityPlayer player, net.minecraft.world.World world, int x, int y,
        int z) {
        return null;
    }

    public void configureModules() {
        dev.aeoptimizer.OrderOptimizer.proxy = new dev.aeoptimizer.ui.CommonProxy();
        dev.aestoragevault.VaultMod.proxy = new dev.aestoragevault.ui.CommonProxy();
    }

    public void init() {}

    public void open(EntityPlayer player, int x, int y, int z, int side) {}

    public void use(EntityPlayer player, int x, int y, int z, int side, boolean build) {}

    public void settings(EntityPlayer player) {}

    public void receive(NBTTagCompound tag) {}
}
