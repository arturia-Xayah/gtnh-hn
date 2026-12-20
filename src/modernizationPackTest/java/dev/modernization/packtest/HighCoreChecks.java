package dev.modernization.packtest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import appeng.api.AEApi;
import appeng.api.util.WorldCoord;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.tile.crafting.TileCraftingTile;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.aeoptimizer.crafting.BlockHighCoreUnit;
import dev.structureterminal.StructureTerminal;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

final class HighCoreChecks {

    private static final int[] CORES = { 16384, 65536, 262144, 1048576 };
    private static final long[] VOLTAGE = { TierEU.RECIPE_UEV, TierEU.RECIPE_UIV, TierEU.RECIPE_UMV,
        TierEU.RECIPE_UXV };
    private static final Materials[] CIRCUIT = { Materials.UIV, Materials.UMV, Materials.UXV, Materials.MAX };

    static void place(World world, int x, int y, int z) {
        Block block = GameRegistry.findBlock(StructureTerminal.ID, "high_core_unit");
        ItemStack storage = AEApi.instance()
            .definitions()
            .blocks()
            .craftingStorage64k()
            .maybeStack(1)
            .get();
        ItemStack old = AEApi.instance()
            .definitions()
            .blocks()
            .craftingAccelerator4096x()
            .maybeStack(1)
            .get();
        world.setBlock(x - 2, y, z, Block.getBlockFromItem(storage.getItem()), storage.getItemDamage(), 3);
        world.setBlock(x - 1, y, z, Block.getBlockFromItem(old.getItem()), old.getItemDamage(), 3);
        for (int i = 0; i < 4; i++) world.setBlock(x + i, y, z, block, i, 3);
    }

    static void verify(World world, int x, int y, int z) throws Exception {
        Block block = GameRegistry.findBlock(StructureTerminal.ID, "high_core_unit");
        ItemStack base = AEApi.instance()
            .definitions()
            .blocks()
            .craftingUnit()
            .maybeStack(1)
            .get();
        for (int i = 0; i < 4; i++) {
            BlockHighCoreUnit.Tile tile = (BlockHighCoreUnit.Tile) world.getTileEntity(x + i, y, z);
            check(tile.isFormed() && tile.acceleratorValue() == CORES[i], "formed tier " + i);
            check(((CraftingCPUCluster) tile.getCluster()).getCoProcessors() == 1396736, "mixed native CPU sum");
            check(block.damageDropped(tile.getBlockMetadata()) == i, "dropped tier");
            NBTTagCompound tag = new NBTTagCompound();
            tile.writeToNBT(tag);
            check(TileEntity.createAndLoadEntity(tag) instanceof BlockHighCoreUnit.Tile, "tile reload");
            ItemStack unit = new ItemStack(block, 1, i);
            ItemStack circuit = GTOreDictUnificator.get(OrePrefixes.circuit, CIRCUIT[i], 2);
            checkAssembly(base, circuit, unit, VOLTAGE[i]);
            if (i == 3)
                checkAssembly(base, GameRegistry.findItemStack("dreamcraft", "PlanckCircuit", 2), unit, VOLTAGE[i]);
            GTRecipe unpack = RecipeMaps.unpackagerRecipes.findRecipeQuery()
                .items(unit)
                .voltage(VOLTAGE[i])
                .find();
            int oreId = OreDictionary.getOreID(
                OrePrefixes.circuit.get(CIRCUIT[i])
                    .toString());
            check(
                unpack != null && unpack.mDuration == 1
                    && unpack.mEUt == VOLTAGE[i]
                    && unpack.mOutputs[0].isItemEqual(base)
                    && unpack.mOutputs[0].stackSize == 1
                    && unpack.mOutputs[1].stackSize == 2
                    && Arrays.stream(OreDictionary.getOreIDs(unpack.mOutputs[1]))
                        .anyMatch(id -> id == oreId),
                "unpack tier " + i);
        }

        // Cross the signed-int boundary via AE's actual addition without placing 2048 tile entities.
        WorldCoord pos = new WorldCoord(x, y, z);
        CraftingCPUCluster extreme = new CraftingCPUCluster(pos, pos);
        Field count = CraftingCPUCluster.class.getDeclaredField("accelerator");
        count.setAccessible(true);
        count.setInt(extreme, 2047 * CORES[3]);
        Method add = CraftingCPUCluster.class.getDeclaredMethod("addTile", TileCraftingTile.class);
        add.setAccessible(true);
        TileCraftingTile largest = (TileCraftingTile) world.getTileEntity(x + 3, y, z);
        add.invoke(extreme, largest);
        add.invoke(extreme, largest);
        check(extreme.getCoProcessors() == Integer.MAX_VALUE - 1, "overflow-safe native sum");
    }

    private static void checkAssembly(ItemStack base, ItemStack circuit, ItemStack unit, long voltage) {
        GTRecipe recipe = RecipeMaps.assemblerRecipes.findRecipeQuery()
            .items(base, circuit)
            .voltage(voltage)
            .find();
        check(
            recipe != null && recipe.mDuration == 100
                && recipe.mEUt == voltage
                && recipe.mOutputs[0].isItemEqual(unit)
                && recipe.mOutputs[0].stackSize == 1,
            "assemble tier " + unit.getItemDamage() + " with " + circuit);
        ItemStack one = circuit.copy();
        one.stackSize = 1;
        check(
            !recipe.isRecipeInputEqual(false, false, new net.minecraftforge.fluids.FluidStack[0], base, one),
            "two circuits required");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
