package dev.aeoptimizer.quantity;

import java.util.List;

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

public final class QuantityCard extends Item implements IUpgradeModule {

    public static QuantityCard INSTANCE;
    public static Upgrades TYPE;

    public static void register() {
        TYPE = Upgrades.valueOf("HN_QUANTITY_LIMIT");
        INSTANCE = new QuantityCard();
        GameRegistry.registerItem(INSTANCE, "subnet_quantity_limit_card");
    }

    public static void setup() {
        for (ItemStack host : Upgrades.ADVANCED_BLOCKING.getSupported()
            .keySet()) TYPE.registerItem(host, 1);
        INSTANCE.setCreativeTab(appeng.core.CreativeTab.instance);
        GameRegistry.addShapelessRecipe(
            new ItemStack(INSTANCE),
            AEApi.instance()
                .definitions()
                .materials()
                .advCard()
                .maybeStack(1)
                .get(),
            net.minecraft.init.Items.comparator,
            net.minecraft.init.Items.redstone);
    }

    private QuantityCard() {
        setUnlocalizedName("aeorderoptimizer.quantity_card");
        setTextureName("appliedenergistics2:ItemMaterial.CardCapacity");
    }

    public Upgrades getType(ItemStack stack) {
        return TYPE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return 0xC2B5EF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings("unchecked")
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        for (String key : new String[] { "install", "strict", "smart" }) lines.addAll(
            net.minecraft.client.Minecraft.getMinecraft().fontRenderer
                .listFormattedStringToWidth(tr("card." + key), 320));
        for (String line : net.minecraft.client.Minecraft.getMinecraft().fontRenderer
            .listFormattedStringToWidth("\u00a7c" + tr("card.performance"), 320)) lines.add("\u00a7c" + line);
    }

    public static String tr(String key) {
        return StatCollector.translateToLocal("aeoptimizer.quantity." + key);
    }
}
