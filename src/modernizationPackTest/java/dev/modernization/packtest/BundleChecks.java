package dev.modernization.packtest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.server.MinecraftServer;

import com.google.gson.GsonBuilder;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.structureterminal.Tags;

/** Verifies all compatibility namespaces are live together in the single test artifact. */
@Mod(
    modid = "modernizationpackchecks",
    name = "GTNH-HN bundle checks",
    version = "1",
    dependencies = "required-after:structureterminal;required-after:aeorderoptimizer;required-after:plasmaforgepower;required-after:aestoragevault")
public final class BundleChecks {

    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) throws Exception {
        if (!Boolean.getBoolean("modernization.tests")) return;
        if (Boolean.getBoolean("structureterminal.powerDebugTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new PowerDebugChecks());
        if (Boolean.getBoolean("structureterminal.wirelessTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new WirelessChecks());
        if (Boolean.getBoolean("structureterminal.locationTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new LocationChecks());
        Map<String, Object> report = new LinkedHashMap<>();
        Map<String, String> modules = new LinkedHashMap<>();
        for (String id : new String[] { "structureterminal", "aeorderoptimizer", "plasmaforgepower",
            "aestoragevault" }) {
            ModContainer container = Loader.instance()
                .getIndexedModList()
                .get(id);
            check(container != null, "missing module " + id);
            check(Tags.VERSION.equals(container.getVersion()), "module version mismatch " + id);
            check("GTNH-HN".equals(container.getName()), "display name mismatch " + id);
            check(
                "assets/structureterminal/textures/items/structure_terminal_logo.png"
                    .equals(container.getMetadata().logoFile),
                "logo mismatch " + id);
            if (!"structureterminal".equals(id))
                check("structureterminal".equals(container.getMetadata().parent), "parent mismatch " + id);
            modules.put(id, container.getVersion());
        }
        check(GameRegistry.findItem("structureterminal", "structure_terminal") != null, "terminal registry lost");
        check(GameRegistry.findBlock("aeorderoptimizer", "core") != null, "optimizer registry lost");
        for (String name : new String[] { "controller", "access", "output", "resonance_casing" })
            check(GameRegistry.findBlock("aestoragevault", name) != null, "vault registry lost " + name);
        check(GameRegistry.findBlock("aestoragevault", "casing") == null, "retired casing block still registered");
        check(GameRegistry.findItem("aestoragevault", "casing") == null, "retired casing item still registered");
        Map<String, String> dependencies = new LinkedHashMap<>();
        for (String[] expected : new String[][] { { "gregtech", "5.09.54.275" },
            { "appliedenergistics2", "rv3-beta-1104-GTNH" }, { "structurelib", "1.4.47" },
            { "modularui2", "2.3.96-1.7.10" }, { "gtnhlib", "0.11.58" }, { "NotEnoughItems", "2.8.175-GTNH" } }) {
            ModContainer dependency = Loader.instance()
                .getIndexedModList()
                .get(expected[0]);
            check(dependency != null, "missing dependency " + expected[0]);
            check(
                expected[1].equals(dependency.getVersion()),
                "wrong runtime dependency " + expected[0] + ": " + dependency.getVersion());
            dependencies.put(expected[0], dependency.getVersion());
        }
        report.put("dependencies", dependencies);
        report.put("pack", System.getProperty("modernization.packVersion", "2.9.1"));
        report.put("passed", true);
        report.put("modules", modules);
        report.put("client_launched", false);
        Files.write(
            MinecraftServer.getServer()
                .getFile("modernization-modules.json")
                .toPath(),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        if (Boolean.getBoolean("structureterminal.transferTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new TransferChecks());
        if (Boolean.getBoolean("structureterminal.multiOutputTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new MultiOutputChecks());
        if (Boolean.getBoolean("structureterminal.mixedOutputTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new MixedOutputChecks());
        if (Boolean.getBoolean("structureterminal.smartBlockingTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new SmartBlockingChecks());
        if (Boolean.getBoolean("structureterminal.quantityTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new QuantityChecks());
        if (Boolean.getBoolean("structureterminal.kindLimitTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new KindLimitChecks());
        if (Boolean.getBoolean("structureterminal.dualBusTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new DualBusChecks());
        if (Boolean.getBoolean("structureterminal.emitterTests")) cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new EmitterChecks());
        if (Boolean.getBoolean("structureterminal.projectorTests")) ProjectorChecks.run();
        if (Boolean.getBoolean("structureterminal.bcRangeTests")) BcRangeChecks.run();
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
