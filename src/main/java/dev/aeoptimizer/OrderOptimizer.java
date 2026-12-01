package dev.aeoptimizer;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.aeoptimizer.network.BlockOptimizer;
import dev.aeoptimizer.network.TileOptimizer;
import dev.aeoptimizer.ui.CommonProxy;

public final class OrderOptimizer {

    public static final String ID = "aeorderoptimizer";
    public static final Logger LOG = LogManager.getLogger(ID);
    public static final OrderOptimizer INSTANCE = new OrderOptimizer();
    public static CommonProxy proxy;
    public static BlockOptimizer BLOCK;

    public void preInit(cpw.mods.fml.common.event.FMLPreInitializationEvent event) {
        dev.aeoptimizer.crafting.BlockHighCoreUnit.register();
        dev.aeoptimizer.dispatch.ItemBatchLimitCard.register();
        dev.aeoptimizer.storage.ItemDualStorageBus.register();
        dev.aeoptimizer.storage.KindLimitCard.register();
        dev.aeoptimizer.quantity.QuantityCard.register();
    }

    public void postInit(cpw.mods.fml.common.event.FMLPostInitializationEvent event) {
        dev.aeoptimizer.crafting.BlockHighCoreUnit.registerRecipes();
        dev.aeoptimizer.dispatch.ItemBatchLimitCard.registerHosts();
        dev.aeoptimizer.storage.ItemDualStorageBus.setup();
        dev.aeoptimizer.storage.KindLimitCard.setup();
        dev.aeoptimizer.quantity.QuantityCard.setup();
    }

    public void serverStarting(cpw.mods.fml.common.event.FMLServerStartingEvent event) {
        event.registerServerCommand(new dev.aeoptimizer.planning.PatternLocations());
    }

    public void serverStopped(cpw.mods.fml.common.event.FMLServerStoppedEvent event) {
        dev.aeoptimizer.planning.PatternLocations.clear();
        dev.aeoptimizer.planning.Reports.GATE.clear();
        dev.aeoptimizer.quantity.QuantityIndex.clear();
        dev.aeoptimizer.emitter.EmitterUpdates.INSTANCE.clear();
    }

    public void init(FMLInitializationEvent event) {
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(dev.aeoptimizer.emitter.EmitterUpdates.INSTANCE);
        BLOCK = new BlockOptimizer();
        GameRegistry.registerBlock(BLOCK, "core");
        dev.structureterminal.compat.NamespaceMigration.tile(TileOptimizer.class, "core", ID + ":core");
        GameRegistry.addRecipe(
            new ItemStack(BLOCK),
            "GQG",
            "RCR",
            "GQG",
            'G',
            Items.gold_ingot,
            'Q',
            Items.quartz,
            'R',
            Items.redstone,
            'C',
            Blocks.crafting_table);
    }
}
