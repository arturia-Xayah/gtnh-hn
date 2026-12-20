package dev.aeoptimizer.crafting;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import appeng.api.AEApi;
import appeng.block.AEBaseItemBlock;
import appeng.block.crafting.BlockCraftingUnit;
import appeng.core.CreativeTab;
import appeng.tile.crafting.TileCraftingTile;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.aeoptimizer.OrderOptimizer;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;

public final class BlockHighCoreUnit extends BlockCraftingUnit {

    private static final String NAME = "high_core_unit";
    private static BlockHighCoreUnit block;

    public static void register() {
        block = new BlockHighCoreUnit();
        GameRegistry.registerBlock(block, AEBaseItemBlock.class, NAME);
        dev.structureterminal.compat.NamespaceMigration.tile(Tile.class, NAME, OrderOptimizer.ID + ":" + NAME);
    }

    private BlockHighCoreUnit() {
        setTileEntity(Tile.class);
        setBlockName(OrderOptimizer.ID + "." + NAME);
        setBlockTextureName(texture(0));
        setCreativeTab(CreativeTab.instance);
    }

    private static int cores(int metadata) {
        return 16_384 << (2 * (metadata & 3));
    }

    private static String texture(int meta) {
        return OrderOptimizer.ID + ":coprocessor/" + cores(meta);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "tile." + OrderOptimizer.ID + "." + NAME + "." + cores(stack.getItemDamage());
    }

    @SideOnly(Side.CLIENT)
    private IIcon[] surface, formed;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons) {
        super.registerBlockIcons(icons);
        surface = new IIcon[4];
        formed = new IIcon[4];
        for (int i = 0; i < surface.length; i++) {
            surface[i] = icons.registerIcon(texture(i));
            dev.aeoptimizer.ui.client.CoprocessorTexture sprite = new dev.aeoptimizer.ui.client.CoprocessorTexture(
                texture(i) + "_fit");
            if (icons instanceof net.minecraft.client.renderer.texture.TextureMap) {
                net.minecraft.client.renderer.texture.TextureMap atlas = (net.minecraft.client.renderer.texture.TextureMap) icons;
                atlas.setTextureEntry(sprite.getIconName(), sprite);
                formed[i] = atlas.getTextureExtry(sprite.getIconName());
            } else formed[i] = surface[i];
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return ((metadata & 8) == 0 ? surface : formed)[metadata & 3];
    }

    public static final class Tile extends TileCraftingTile {

        @Override
        public boolean isAccelerator() {
            return true;
        }

        @Override
        public int acceleratorValue() {
            return cores(getBlockMetadata());
        }

        @Override
        protected ItemStack getItemFromTile(Object tile) {
            // AE creates the proxy before the world is attached, then refreshes its icon onReady().
            return new ItemStack(block, 1, worldObj == null ? 0 : getBlockMetadata() & 3);
        }
    }

    public static void registerRecipes() {
        ItemStack base = AEApi.instance()
            .definitions()
            .blocks()
            .craftingUnit()
            .maybeStack(1)
            .get();
        Materials[] circuits = { Materials.UIV, Materials.UMV, Materials.UXV, Materials.MAX };
        long[] voltage = { TierEU.RECIPE_UEV, TierEU.RECIPE_UIV, TierEU.RECIPE_UMV, TierEU.RECIPE_UXV };
        for (int i = 0; i < circuits.length; i++) {
            ItemStack unit = new ItemStack(block, 1, i);
            GTValues.RA.stdBuilder()
                .itemInputs(base.copy(), new Object[] { OrePrefixes.circuit.get(circuits[i]), 2 })
                .itemOutputs(unit.copy())
                .duration(100)
                .eut(voltage[i])
                .addTo(RecipeMaps.assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(unit)
                .itemOutputs(base.copy(), GTOreDictUnificator.get(OrePrefixes.circuit, circuits[i], 2))
                .duration(1)
                .eut(voltage[i])
                .addTo(RecipeMaps.unpackagerRecipes);
        }
    }
}
