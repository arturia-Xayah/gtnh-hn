package dev.aeoptimizer.dispatch;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import appeng.api.AEApi;
import appeng.api.config.Upgrades;
import appeng.api.implementations.items.IUpgradeModule;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemBatchLimitCard extends Item implements IUpgradeModule {

    public static Upgrades TYPE;
    public static ItemBatchLimitCard INSTANCE;

    public static void register() {
        // Added during enum initialization, before enum maps/caches, on Java 8 and lwjgl3ify Java 17+.
        TYPE = Upgrades.valueOf("MODERNIZATION_BATCH_LIMIT");
        INSTANCE = new ItemBatchLimitCard();
        GameRegistry.registerItem(INSTANCE, "batch_dispatch_limit_card");
    }

    public static void registerHosts() {
        // Match the native Advanced Blocking Card's supported block/part interfaces, including AE2FC.
        for (ItemStack host : Upgrades.ADVANCED_BLOCKING.getSupported()
            .keySet()) TYPE.registerItem(host, 1);
        TYPE.registerItem(
            AEApi.instance()
                .definitions()
                .parts()
                .p2PTunnelMEInterface(),
            1);
        Item dualTunnel = GameRegistry.findItem("ae2fc", "part_fluid_p2p_interface");
        if (dualTunnel != null) TYPE.registerItem(new ItemStack(dualTunnel), 1);
        INSTANCE.setCreativeTab(appeng.core.CreativeTab.instance);
        GameRegistry.addShapelessRecipe(
            new ItemStack(INSTANCE),
            AEApi.instance()
                .definitions()
                .materials()
                .advCard()
                .maybeStack(1)
                .get(),
            net.minecraft.init.Items.comparator);
    }

    private ItemBatchLimitCard() {
        setUnlocalizedName("aeorderoptimizer.batch_limit_card");
        setTextureName("appliedenergistics2:ItemMaterial.CardCapacity");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    public Upgrades getType(ItemStack stack) {
        return TYPE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return 0x99CCFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings("unchecked")
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        for (String key : new String[] { "install", "limit", "strict", "smart", "small" }) lines.addAll(
            net.minecraft.client.Minecraft.getMinecraft().fontRenderer
                .listFormattedStringToWidth(StatCollector.translateToLocal("aeoptimizer.batch.card." + key), 320));
    }
}
