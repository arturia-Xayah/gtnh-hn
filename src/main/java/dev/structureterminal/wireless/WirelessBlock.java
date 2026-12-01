package dev.structureterminal.wireless;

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
import net.minecraftforge.oredict.ShapedOreRecipe;

import appeng.api.AEApi;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.structureterminal.StructureTerminal;

public final class WirelessBlock extends BlockContainer {

    public static WirelessBlock INSTANCE;
    public static int renderId;
    @SideOnly(Side.CLIENT)
    public IIcon inputIcon;
    @SideOnly(Side.CLIENT)
    public IIcon outputIcon;
    @SideOnly(Side.CLIENT)
    public IIcon backIcon;

    private WirelessBlock() {
        super(Material.iron);
        setHardness(4);
        setResistance(8);
        setStepSound(soundTypeMetal);
        setBlockName("structureterminal.wireless_cable");
        setCreativeTab(CreativeTabs.tabRedstone);
    }

    public static void register() {
        INSTANCE = new WirelessBlock();
        GameRegistry.registerBlock(INSTANCE, Item.class, "wireless_cable");
        dev.structureterminal.compat.NamespaceMigration
            .tile(WirelessTile.class, "wireless_cable", "structureterminal.wireless_cable");
        WirelessTeams.init();
    }

    public static void recipe() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(INSTANCE, 2),
                "EPE",
                "PCP",
                "EPE",
                'C',
                AEApi.instance()
                    .definitions()
                    .blocks()
                    .controller()
                    .maybeStack(1)
                    .get(),
                'P',
                AEApi.instance()
                    .definitions()
                    .parts()
                    .p2PTunnelME()
                    .maybeStack(1)
                    .get(),
                'E',
                AEApi.instance()
                    .definitions()
                    .blocks()
                    .energyCellDense()
                    .maybeStack(1)
                    .get()));
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new WirelessTile();
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase entity, ItemStack stack) {
        WirelessTile t = (WirelessTile) w.getTileEntity(x, y, z);
        if (t == null || w.isRemote) return;
        if (entity instanceof EntityPlayer) t.owner = ((EntityPlayer) entity).getUniqueID()
            .toString();
        t.face(
            ForgeDirection
                .getOrientation(net.minecraft.block.BlockPistonBase.determineOrientation(w, x, y, z, entity)));
        t.markDirty();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (!w.isRemote) {
            WirelessTile t = (WirelessTile) w.getTileEntity(x, y, z);
            if (t != null && t.permitted(p)) p.openGui(StructureTerminal.instance, WirelessMenu.ID, w, x, y, z);
            else p.addChatMessage(new net.minecraft.util.ChatComponentTranslation("wireless.error.permission"));
        }
        return true;
    }

    @Override
    public boolean rotateBlock(World w, int x, int y, int z, ForgeDirection axis) {
        TileEntity t = w.getTileEntity(x, y, z);
        if (!(t instanceof WirelessTile) || axis == ForgeDirection.UNKNOWN) return false;
        if (!w.isRemote) ((WirelessTile) t).face(axis);
        return true;
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block block) {
        TileEntity t = w.getTileEntity(x, y, z);
        if (t instanceof WirelessTile) ((WirelessTile) t).neighborChanged();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileEntity tile = w.getTileEntity(x, y, z);
        if (!w.isRemote && tile instanceof WirelessTile) WirelessDirectory.get()
            .detach((WirelessTile) tile, true);
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister atlas) {
        blockIcon = atlas.registerIcon("structureterminal:wireless_cable_side");
        inputIcon = atlas.registerIcon("structureterminal:wireless_cable_input");
        outputIcon = atlas.registerIcon("structureterminal:wireless_cable_output");
        backIcon = atlas.registerIcon("structureterminal:wireless_cable_back");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 3 ? inputIcon : side == 2 ? backIcon : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof WirelessTile)) return getIcon(side, 0);
        WirelessTile cable = (WirelessTile) tile;
        if (side == cable.front.ordinal()) return cable.input ? inputIcon : outputIcon;
        return side == cable.front.getOpposite()
            .ordinal() ? backIcon : blockIcon;
    }

    public static final class Item extends ItemBlock {

        public Item(Block b) {
            super(b);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer p, List list, boolean advanced) {
            for (int i = 0; i < 5; i++) list.add(StatCollector.translateToLocal("wireless.tooltip." + i));
        }
    }
}
