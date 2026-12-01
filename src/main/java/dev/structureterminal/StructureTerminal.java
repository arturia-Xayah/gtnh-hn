package dev.structureterminal;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.structureterminal.bridge.StructureScanner;
import dev.structureterminal.net.TerminalNetwork;
import dev.structureterminal.server.BuildService;

@Mod(
    modid = StructureTerminal.ID,
    name = StructureTerminal.DISPLAY_NAME,
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:structurelib@[1.4.45,);required-after:appliedenergistics2;required-after:unimixins;required-after:gregtech;required-after:modularui2")
public final class StructureTerminal {

    public static final String DISPLAY_NAME = "GTNH-HN";
    public static final String ID = dev.structureterminal.compat.NamespaceIds.ID;
    @Mod.Instance(ID)
    public static StructureTerminal instance;
    public static Item item;
    private java.io.File configFile;
    @SidedProxy(
        clientSide = "dev.structureterminal.client.ClientProxy",
        serverSide = "dev.structureterminal.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.configureModules();
        // Existing preferences remain authoritative; a mod-ID rename must not reset them.
        configFile = new java.io.File(event.getModConfigurationDirectory(), "structureterminal.cfg");
        TerminalConfig.load(configFile);
        TerminalConfig.loadRecipes(event.getModConfigurationDirectory());
        dev.structureterminal.projection.ProjectorBlock.register();
        dev.structureterminal.wireless.WirelessBlock.register();
        dev.structureterminal.debug.PowerDebugBlock.register();
        FMLCommonHandler.instance()
            .bus()
            .register(new dev.structureterminal.projection.GateTravel());
        dev.structureterminal.packing.PackingItems.register();
        GameRegistry.registerItem(dev.structureterminal.transfer.TransferTool.ITEM, "me_transfer");
        dev.structureterminal.pattern.IntegratedPattern.register();
        FMLCommonHandler.instance()
            .bus()
            .register(dev.structureterminal.pattern.IntegratedPatternOpening.INSTANCE);
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, proxy);
        item = new TerminalItem();
        GameRegistry.registerItem(item, "structure_terminal");
        TerminalNetwork.init();
        MinecraftForge.EVENT_BUS.register(new StructureScanner());
        FMLCommonHandler.instance()
            .bus()
            .register(BuildService.INSTANCE);
        if (cpw.mods.fml.common.Loader.isModLoaded("BuildCraft|Builders"))
            MinecraftForge.EVENT_BUS.register(new dev.structureterminal.bc.RangeAccess());
        proxy.init();
        dev.aeoptimizer.OrderOptimizer.INSTANCE.preInit(event);
        dev.aestoragevault.VaultMod.INSTANCE.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        dev.aeoptimizer.OrderOptimizer.INSTANCE.init(event);
        dev.aestoragevault.VaultMod.INSTANCE.init(event);
        cpw.mods.fml.common.event.FMLInterModComms
            .sendMessage("Waila", "register", "dev.structureterminal.wireless.WirelessWaila.register");
        dev.structureterminal.projection.ProjectorBlock.recipe();
        dev.structureterminal.wireless.WirelessBlock.recipe();
        dev.structureterminal.stocking.MixedInputs.register();
        dev.structureterminal.output.MixedOutputs.register();
        dev.structureterminal.packing.PackingItems.recipe();
        dev.structureterminal.transfer.TransferTool.recipe();
        dev.structureterminal.pattern.IntegratedPattern.recipe();
        dev.structureterminal.packing.PackingService.configure(configFile);
        Item projector = GameRegistry.findItem("structurelib", "item.structurelib.constructableTrigger");
        if (projector != null) GameRegistry
            .addShapelessRecipe(new ItemStack(item), new ItemStack(projector), Items.ender_pearl, Items.book);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        dev.aeoptimizer.OrderOptimizer.INSTANCE.postInit(event);
        dev.structureterminal.stocking.MixedInputs.registerRecipes();
    }

    @Mod.EventHandler
    public void stopped(cpw.mods.fml.common.event.FMLServerStoppedEvent e) {
        dev.aeoptimizer.OrderOptimizer.INSTANCE.serverStopped(e);
        dev.aestoragevault.VaultMod.INSTANCE.stop(e);
        dev.structureterminal.server.BuildService.INSTANCE.clearScenes();
        dev.structureterminal.wireless.WirelessTeams.clear();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        dev.aeoptimizer.OrderOptimizer.INSTANCE.serverStarting(event);
        event.registerServerCommand(new dev.structureterminal.server.AuditCommand());
    }

    @Mod.EventHandler
    public void missingMappings(cpw.mods.fml.common.event.FMLMissingMappingsEvent event) {
        dev.structureterminal.compat.NamespaceMigration.missing(event);
    }

    @cpw.mods.fml.common.network.NetworkCheckHandler
    public boolean compatible(java.util.Map<String, String> remote, cpw.mods.fml.relauncher.Side side) {
        return Tags.VERSION.equals(remote.get(ID));
    }
}
