package dev.structureterminal.transfer;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import appeng.api.AEApi;
import appeng.api.config.SecurityPermissions;
import appeng.api.definitions.IMaterials;
import appeng.api.features.IWirelessTermHandler;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.ISecurityGrid;
import appeng.api.util.DimensionalCoord;
import appeng.helpers.WirelessTerminalGuiObject;
import appeng.tile.misc.TileSecurity;
import appeng.tile.networking.TileWireless;
import cpw.mods.fml.common.registry.GameRegistry;

public final class TransferTool extends Item {

    public static final TransferTool ITEM = new TransferTool();

    private TransferTool() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.tabTools);
        setUnlocalizedName("structureterminal.me_transfer");
        setTextureName("appliedenergistics2:ToolWirelessKit");
    }

    public static void recipe() {
        IMaterials m = AEApi.instance()
            .definitions()
            .materials();
        GameRegistry.addShapelessRecipe(
            new ItemStack(ITEM),
            m.wireless()
                .maybeStack(1)
                .get(),
            m.annihilationCore()
                .maybeStack(1)
                .get(),
            m.formationCore()
                .maybeStack(1)
                .get());
    }

    public static void say(EntityPlayer p, String key, Object... args) {
        p.addChatComponentMessage(new ChatComponentTranslation("hn.transfer." + key, args));
    }

    private static boolean permitted(IGridNode node, EntityPlayer player) {
        return node != null && node.isActive()
            && ((ISecurityGrid) node.getGrid()
                .getCache(ISecurityGrid.class)).hasPermission(player, SecurityPermissions.INJECT);
    }

    private static void bind(NBTTagCompound tag, EntityPlayer p, String key) {
        tag.setString("Network", key);
        tag.setString(
            "User",
            p.getUniqueID()
                .toString());
        p.inventory.markDirty();
    }

    // Resolve only on use. An existing binding is stable even if the hotbar is rearranged.
    private static IGrid destination(NBTTagCompound tag, EntityPlayer p) {
        String bound = tag.getString("User")
            .equals(
                p.getUniqueID()
                    .toString()) ? tag.getString("Network") : "";
        IGrid candidate = null;
        String chosen = null;
        ItemStack worn = appeng.util.Platform.isBaublesLoaded
            ? appeng.util.PlayerInventoryUtil.getWirelessTerminalFromBaubles(p)
            : null;
        for (int slot = -1; slot < p.inventory.mainInventory.length; slot++) {
            ItemStack stack = slot < 0 ? worn : p.inventory.mainInventory[slot];
            if (stack == null) continue;
            IWirelessTermHandler h = AEApi.instance()
                .registries()
                .wireless()
                .getWirelessTerminalHandler(stack);
            if (h == null) continue;
            String key = h.getEncryptionKey(stack);
            if (key == null || key.isEmpty() || !bound.isEmpty() && !bound.equals(key)) continue;
            if (!h.hasInfinityPower(stack) && !h.hasPower(p, 1, stack)) continue;
            WirelessTerminalGuiObject access = new WirelessTerminalGuiObject(h, stack, p, p.worldObj, slot, 0, 0);
            IGridNode node = access.getActionableNode();
            if (!permitted(node, p)) continue;
            if (candidate != null && candidate != node.getGrid()) {
                say(p, "ambiguous");
                return null;
            }
            candidate = node.getGrid();
            chosen = key;
        }
        if (candidate != null) {
            if (bound.isEmpty()) bind(tag, p, chosen);
            return candidate;
        }
        if (bound.isEmpty()) {
            // Unpaired tool with no usable terminal. Look up owned, reachable secured grids only
            // during this interaction; never enumerate network contents or run a tick listener.
            int owner = AEApi.instance()
                .registries()
                .players()
                .getID(p);
            TileSecurity found = null;
            for (IGrid grid : appeng.hooks.TickHandler.INSTANCE.getGridList()) {
                ISecurityGrid security = grid.getCache(ISecurityGrid.class);
                if (!security.isAvailable() || security.getOwner() != owner || !inRange(grid, p)) continue;
                for (IGridNode node : grid.getMachines(TileSecurity.class)) {
                    if (!permitted(node, p)) continue;
                    if (found != null) {
                        say(p, "ambiguous");
                        return null;
                    }
                    found = (TileSecurity) node.getMachine();
                }
            }
            if (found != null) {
                bind(tag, p, Long.toString(found.getSecurityKey()));
                return found.getActionableNode()
                    .getGrid();
            }
            say(p, "unbound");
        } else {
            Object station = null;
            try {
                station = AEApi.instance()
                    .registries()
                    .locatable()
                    .getLocatableBy(Long.parseLong(bound));
            } catch (NumberFormatException ignored) {}
            if (station instanceof TileSecurity) {
                IGridNode node = ((TileSecurity) station).getActionableNode();
                if (permitted(node, p) && inRange(node.getGrid(), p)) return node.getGrid();
            }
            say(p, "offline");
        }
        return null;
    }

    private static boolean inRange(IGrid grid, EntityPlayer player) {
        for (IGridNode node : grid.getMachines(TileWireless.class)) {
            TileWireless ap = (TileWireless) node.getMachine();
            DimensionalCoord pos = ap.getLocation();
            double range = ap.getRange();
            if (ap.isActive() && pos.getWorld() == player.worldObj
                && player.getDistanceSq(pos.x, pos.y, pos.z) < range * range) return true;
        }
        return false;
    }

    @Override
    public boolean onItemUseFirst(ItemStack tool, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (w.isRemote || !p.isSneaking()) return false;
        TileEntity tile = w.getTileEntity(x, y, z);
        if (!p.canPlayerEdit(x, y, z, side, tool) || !w.canMineBlock(p, x, y, z)) {
            say(p, "denied");
            return true;
        }
        if (!tool.hasTagCompound()) tool.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = tool.getTagCompound();
        if (tag.hasKey("Pending") && !tag.getString("User")
            .equals(
                p.getUniqueID()
                    .toString())) {
            say(p, "owner");
            return true;
        }
        if (tile instanceof TileSecurity) {
            TileSecurity station = (TileSecurity) tile;
            if (tag.hasKey("Pending")) say(p, "pending");
            else if (permitted(station.getActionableNode(), p)) {
                bind(tag, p, Long.toString(station.getSecurityKey()));
                say(p, "bound");
            } else say(p, "denied");
            return true;
        }
        if (!TransferContents.supports(tile)) {
            say(p, "unsupported");
            return true;
        }
        IGrid grid = destination(tag, p);
        if (grid != null) TransferContents.run(tile, p, tag, grid);
        return true;
    }

    @Override
    public boolean onItemUse(ItemStack tool, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy,
        float hz) {
        return w.isRemote && p.isSneaking();
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Override
    public void addInformation(ItemStack stack, EntityPlayer p, List list, boolean advanced) {
        list.add(StatCollector.translateToLocal("hn.transfer.use"));
        list.add(StatCollector.translateToLocal("hn.transfer.link"));
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("Network")) list.add(StatCollector.translateToLocal("hn.transfer.bound"));
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("Pending")) list.add(StatCollector.translateToLocal("hn.transfer.pending"));
    }
}
