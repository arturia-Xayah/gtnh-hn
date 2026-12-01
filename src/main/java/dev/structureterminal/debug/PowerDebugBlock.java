package dev.structureterminal.debug;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.structureterminal.StructureTerminal;

public final class PowerDebugBlock extends BlockContainer {

    public static PowerDebugBlock INSTANCE;
    @SideOnly(Side.CLIENT)
    private IIcon frontIcon, offIcon;

    private PowerDebugBlock() {
        super(Material.iron);
        setHardness(4);
        setResistance(8);
        setStepSound(soundTypeMetal);
        setBlockName("structureterminal.power_debug");
        setCreativeTab(CreativeTabs.tabRedstone);
    }

    public static void register() {
        INSTANCE = new PowerDebugBlock();
        GameRegistry.registerBlock(INSTANCE, Item.class, "power_debug");
        dev.structureterminal.compat.NamespaceMigration
            .tile(PowerDebugTile.class, "power_debug", "structureterminal.power_debug");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new PowerDebugTile();
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase p, ItemStack stack) {
        TileEntity t = w.getTileEntity(x, y, z);
        if (!w.isRemote && t instanceof PowerDebugTile) ((PowerDebugTile) t).face(
            ForgeDirection.getOrientation(net.minecraft.block.BlockPistonBase.determineOrientation(w, x, y, z, p)));
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (!w.isRemote) p.openGui(StructureTerminal.instance, PowerDebugMenu.ID, w, x, y, z);
        return true;
    }

    @Override
    public boolean rotateBlock(World w, int x, int y, int z, ForgeDirection side) {
        TileEntity t = w.getTileEntity(x, y, z);
        if (!(t instanceof PowerDebugTile) || side == null || side == ForgeDirection.UNKNOWN) return false;
        if (!w.isRemote) ((PowerDebugTile) t).face(side);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister atlas) {
        blockIcon = atlas.registerIcon("structureterminal:wireless_cable_side");
        frontIcon = atlas.registerIcon("structureterminal:wireless_cable_input");
        offIcon = atlas.registerIcon("structureterminal:wireless_cable_back");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 3 ? frontIcon : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int side) {
        TileEntity t = w.getTileEntity(x, y, z);
        if (t instanceof PowerDebugTile && side == ((PowerDebugTile) t).front.ordinal())
            return ((PowerDebugTile) t).enabled ? frontIcon : offIcon;
        return blockIcon;
    }

    public static final class Item extends ItemBlock {

        public Item(Block block) {
            super(block);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer p, List lines, boolean advanced) {
            for (int i = 0; i < 4; i++) lines.add(StatCollector.translateToLocal("powerdebug.tip." + i));
        }
    }
}
