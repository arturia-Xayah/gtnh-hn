package dev.modernization.packtest;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.structureterminal.debug.*;
import dev.structureterminal.wireless.*;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.util.GTOreDictUnificator;

public final class PowerDebugChecks {

    private int tick;
    private boolean done;
    private WorldServer world;
    private FakePlayer player;
    private PowerDebugTile direct, cable, wireless, manual;
    private WirelessTile input, cableOutput;
    private PowerDebugTile wirelessCable;
    private IGregTechTileEntity cableHatch;
    private BigInteger pausedWirelessCable;
    private final List<IGregTechTileEntity> sources = new ArrayList<>();
    private final List<String> tests = new ArrayList<>();
    private final Map<String, Object> report = new LinkedHashMap<>();
    private BigInteger pausedDirect, pausedCable, pausedWireless;

    private void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private void pass(String label) {
        tests.add(label);
    }

    private PowerDebugTile load(int x, int z) {
        world.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        world.setBlock(x, 100, z, PowerDebugBlock.INSTANCE, 0, 3);
        PowerDebugTile t = (PowerDebugTile) world.getTileEntity(x, 100, z);
        check(t != null, "registered tile");
        t.face(ForgeDirection.WEST);
        return t;
    }

    private IGregTechTileEntity gt(ItemStack stack, int x, int z) {
        world.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        check(
            ((ItemBlock) stack.getItem())
                .placeBlockAt(stack, player, world, x, 100, z, 1, 0, 0, 0, stack.getItemDamage()),
            "GT place");
        IGregTechTileEntity t = (IGregTechTileEntity) world.getTileEntity(x, 100, z);
        t.setFrontFacing(ForgeDirection.EAST);
        return t;
    }

    private void source(int x, int z) {
        sources.add(gt(ItemList.Hatch_Dynamo_LV.get(1), x, z));
    }

    private WirelessTile endpoint(int x, int z, boolean isInput, WirelessDirectory.Channel channel) {
        world.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        world.setBlock(x, 100, z, WirelessBlock.INSTANCE, 0, 3);
        WirelessTile t = (WirelessTile) world.getTileEntity(x, 100, z);
        t.owner = player.getUniqueID()
            .toString();
        t.input = isInput;
        t.face(isInput ? ForgeDirection.WEST : ForgeDirection.EAST);
        t.join(channel);
        t.updateEntity();
        return t;
    }

    private void setup() {
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "PowerDebugTest"));
        direct = load(1, 0);
        direct.enabled(true);
        source(0, 0);
        cable = load(3, 8);
        cable.enabled(true);
        source(0, 8);
        IGregTechTileEntity wireA = gt(GTOreDictUnificator.get(OrePrefixes.cableGt04, Materials.Copper, 1), 1, 8);
        IGregTechTileEntity wireB = gt(GTOreDictUnificator.get(OrePrefixes.cableGt04, Materials.Copper, 1), 2, 8);
        for (IGregTechTileEntity wire : new IGregTechTileEntity[] { wireA, wireB }) {
            gregtech.api.metatileentity.implementations.MTECable meta = (gregtech.api.metatileentity.implementations.MTECable) wire
                .getMetaTileEntity();
            check(
                meta.connect(ForgeDirection.WEST) > 0 && meta.connect(ForgeDirection.EAST) > 0,
                "native GT6 cable connections");
        }
        wireless = load(21, 0);
        wireless.enabled(true);
        source(8, 0);
        WirelessDirectory.Channel c = WirelessDirectory.get()
            .create(WirelessTeams.personal(player), "debug_负载");
        input = endpoint(9, 0, true, c);
        endpoint(20, 0, false, c);
        manual = load(32, 0);
        wirelessCable = load(11, 16);
        wirelessCable.enabled(true);
        cableOutput = cableRoute(16);
        cableHatch = gt(ItemList.Hatch_Energy_LV.get(1), 11, 24);
        cableHatch.setFrontFacing(ForgeDirection.WEST);
        cableRoute(24);
    }

    private WirelessTile cableRoute(int z) {
        source(0, z);
        WirelessDirectory.Channel channel = WirelessDirectory.get()
            .create(WirelessTeams.personal(player), "cable_" + z);
        endpoint(1, z, true, channel);
        WirelessTile output = endpoint(8, z, false, channel);
        for (int x = 9; x <= 10; x++) {
            IGregTechTileEntity t = gt(GTOreDictUnificator.get(OrePrefixes.cableGt04, Materials.Copper, 1), x, z);
            gregtech.api.metatileentity.implementations.MTECable cable = (gregtech.api.metatileentity.implementations.MTECable) t
                .getMetaTileEntity();
            check(
                cable.connect(ForgeDirection.WEST) > 0 && cable.connect(ForgeDirection.EAST) > 0,
                "wireless cable connection");
        }
        return output;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (done || e.phase != TickEvent.Phase.END) return;
        try {
            tick++;
            if (tick == 1) setup();
            for (IGregTechTileEntity t : sources) ((MetaTileEntity) t.getMetaTileEntity()).setEUVar(10000);
            if (tick == 80) {
                report.put(
                    "native_direct_eu",
                    direct.history.totalEU()
                        .toString());
                report.put(
                    "native_cable_eu",
                    cable.history.totalEU()
                        .toString());
                report.put(
                    "native_wireless_eu",
                    wireless.history.totalEU()
                        .toString());
                check(
                    "32.00".equals(
                        direct.history.window(world.getTotalWorldTime(), 20)
                            .voltage()),
                    "native direct voltage");
                check(
                    "30.00".equals(
                        wireless.history.window(world.getTotalWorldTime(), 20)
                            .voltage()),
                    "native wireless loss reflected in voltage");
                check(
                    direct.history.totalEU()
                        .signum() > 0,
                    "native dynamo direct");
                check(
                    cable.history.totalEU()
                        .signum() > 0,
                    "native dynamo via real GT cable");
                check(
                    wireless.history.totalEU()
                        .signum() > 0,
                    "native dynamo via HN wireless");
                pass("Actual GT dynamo -> load, GT copper cable -> load, HN wireless -> load");
                check(
                    wirelessCable.history.totalEU()
                        .signum() > 0,
                    "wireless output -> two GT cables -> debug load");
                check(cableHatch.getStoredEU() > 0, "wireless output -> two GT cables -> native energy hatch");
                check("connected".equals(cableOutput.status()), "GT cable accepted by status check");
                report.put(
                    "wireless_cable_load_eu",
                    wirelessCable.history.totalEU()
                        .toString());
                report.put("wireless_cable_hatch_eu", cableHatch.getStoredEU());
                pass(
                    "Wireless output through actual GT cables reaches debug load and energy hatch; GUI status is connected");
                pausedWirelessCable = wirelessCable.history.totalEU();
                wirelessCable.enabled(false);
                direct.enabled(false);
                cable.enabled(false);
                wireless.enabled(false);
                pausedDirect = direct.history.totalEU();
                pausedCable = cable.history.totalEU();
                pausedWireless = wireless.history.totalEU();
                manualChecks();
            }
            if (tick == 120) {
                check(
                    direct.history.totalEU()
                        .equals(pausedDirect)
                        && cable.history.totalEU()
                            .equals(pausedCable)
                        && wireless.history.totalEU()
                            .equals(pausedWireless),
                    "stop never drains source");
                check(
                    input.injectEnergyUnits(ForgeDirection.WEST, 32, 1000000) == 0,
                    "wireless rejected amps returned upstream");
                check(
                    wirelessCable.history.totalEU()
                        .equals(pausedWirelessCable),
                    "cabled wireless load stop");
                check(
                    "0.00".equals(
                        direct.history.window(world.getTotalWorldTime(), 20)
                            .current()),
                    "idle completed second current zero");
                pass("Stopped direct/cable/wireless receivers reject energy and recent current decays to zero");
                wirelessCable.enabled(true);
                direct.enabled(true);
                cable.enabled(true);
                wireless.enabled(true);
            }
            if (tick == 160) {
                check(
                    direct.history.totalEU()
                        .compareTo(pausedDirect) > 0
                        && cable.history.totalEU()
                            .compareTo(pausedCable) > 0
                        && wireless.history.totalEU()
                            .compareTo(pausedWireless) > 0,
                    "resume without cable replacement");
                pass("Start again restores all three paths without replacing cables");
                check(
                    wirelessCable.history.totalEU()
                        .compareTo(pausedWirelessCable) > 0,
                    "cabled wireless load resumes");
                cableOutput.face(ForgeDirection.NORTH);
                pausedWirelessCable = wirelessCable.history.totalEU();
                check("noReceiver".equals(cableOutput.status()), "wrong output face status");
            }
            if (tick == 180) {
                check(
                    wirelessCable.history.totalEU()
                        .equals(pausedWirelessCable),
                    "rotated output stops old path");
                cableOutput.face(ForgeDirection.EAST);
                IGregTechTileEntity t = (IGregTechTileEntity) world.getTileEntity(9, 100, 16);
                gregtech.api.metatileentity.implementations.MTECable c = (gregtech.api.metatileentity.implementations.MTECable) t
                    .getMetaTileEntity();
                report.put("cable_connected_after_rotation", c.isConnectedAtSide(ForgeDirection.WEST));
                report.put("status_after_rotation", cableOutput.status());
                // GT6-style cables disconnect a face that stops accepting/outputting energy; reconnect as a player
                // would.
                check(c.connect(ForgeDirection.WEST) > 0, "native reconnect after rotating output back");
            }
            if (tick == 220) {
                check(
                    wirelessCable.history.totalEU()
                        .compareTo(pausedWirelessCable) > 0,
                    "output target cache recovers after native cable reconnect");
                pass(
                    "Wireless -> cables -> debug load: stop/start and rotated output recover after native cable reconnect");
                finish(null);
            }
        } catch (Throwable ex) {
            ex.printStackTrace();
            try {
                finish(ex.toString());
            } catch (Exception fail) {
                throw new RuntimeException(fail);
            }
        }
    }

    private void manualChecks() throws Exception {
        check(!manual.enabled, "default off");
        check(manual.injectEnergyUnits(ForgeDirection.WEST, 32, 1) == 0, "off");
        manual.enabled(true);
        for (ForgeDirection face : ForgeDirection.VALID_DIRECTIONS) {
            manual.face(face);
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                check(
                    manual.injectEnergyUnits(side, 128, 2) == (side == face ? 2 : 0),
                    "one input face " + face + " / " + side);
                check(!manual.outputsEnergyTo(side), "never emits");
            }
        }
        check(manual.injectEnergyUnits(ForgeDirection.UNKNOWN, 128, 1) == 0, "unknown face");
        manual.face(ForgeDirection.WEST);
        manual.reset();
        check(
            manual.injectEnergyUnits(ForgeDirection.WEST, 0, 1) == 0
                && manual.injectEnergyUnits(ForgeDirection.WEST, 1, -1) == 0,
            "invalid arguments");
        for (int i = 0; i < 2; i++) check(
            manual.injectEnergyUnits(ForgeDirection.WEST, Long.MAX_VALUE, Long.MAX_VALUE) == Long.MAX_VALUE,
            "no per call or per tick clamp");
        BigInteger a = BigInteger.valueOf(Long.MAX_VALUE)
            .multiply(BigInteger.valueOf(2));
        check(
            manual.history.totalAmps()
                .equals(a),
            "amps beyond long");
        check(
            manual.history.totalEU()
                .equals(a.multiply(BigInteger.valueOf(Long.MAX_VALUE))),
            "EU beyond long");
        pass("All six rotations, wrong sides, off, invalid packets and repeated Long.MAX_VALUE packets");
        NBTTagCompound saved = new NBTTagCompound();
        manual.writeToNBT(saved);
        PowerDebugTile restored = new PowerDebugTile();
        restored.readFromNBT(saved);
        check(
            restored.enabled && restored.front == ForgeDirection.WEST
                && restored.history.totalEU()
                    .signum() == 0,
            "NBT settings only");
        player.setPosition(manual.xCoord + .5, 101, manual.zCoord + .5);
        player.capabilities.allowEdit = true;
        PowerDebugMenu m = new PowerDebugMenu(manual);
        m.windowId = 77;
        player.openContainer = m;
        NBTTagCompound action = new NBTTagCompound();
        action.setInteger("window", 77);
        action.setInteger("action", 1);
        action.setBoolean("enabled", false);
        check(m.apply(player, action) && !manual.enabled, "GUI stop");
        action.setInteger("window", 78);
        action.setBoolean("enabled", true);
        check(!m.apply(player, action) && !manual.enabled, "stale menu");
        action.setInteger("window", 77);
        player.setPosition(100, 101, 0);
        check(!m.apply(player, action), "distance");
        player.setPosition(manual.xCoord + .5, 101, .5);
        player.capabilities.allowEdit = false;
        check(!m.apply(player, action), "edit permission");
        player.capabilities.allowEdit = true;
        check(m.apply(player, action) && manual.enabled, "GUI start");
        action.setInteger("action", 3);
        action.setInteger("face", 999);
        check(!m.apply(player, action) && manual.front == ForgeDirection.WEST, "invalid face");
        action.setInteger("face", 1);
        check(m.apply(player, action) && manual.front == ForgeDirection.UP, "GUI face");
        action.setInteger("action", 2);
        check(
            m.apply(player, action) && manual.history.totalEU()
                .signum() == 0,
            "GUI reset");
        player.openContainer = player.inventoryContainer;
        check(!m.apply(player, action), "closed menu");
        NBTTagCompound snap = manual.snapshot();
        check(
            snap.getTagList("rows", 10)
                .tagCount() == 6,
            "six second-or-longer GUI windows");
        for (int i = 0; i < 6; i++) check(
            snap.getTagList("rows", 10)
                .getCompoundTagAt(i)
                .getInteger("resolution") >= 20,
            "no tick rows");
        manual.history.record(world.getTotalWorldTime() - 20, gregtech.api.enums.GTValues.V[9], 1);
        manual.enabled(true);
        NBTTagCompound tierRow = manual.snapshot()
            .getTagList("rows", 10)
            .getCompoundTagAt(1);
        check(
            tierRow.getInteger("tier") == 9 && "1.00".equals(tierRow.getString("equivalentAmps")),
            "UHV equivalent in actual GUI snapshot");
        byte[] encoded = net.minecraft.nbt.CompressedStreamTools.compress(snap);
        check(encoded.length < 4096, "bounded GUI packet");
        report.put("gui_snapshot_compressed_bytes", encoded.length);
        pass("Settings NBT, GUI start/stop/reset/facing, permission/window/distance validation and bounded snapshot");
        PowerHistory perf = new PowerHistory();
        long begin = System.nanoTime();
        for (int i = 0; i < 100000; i++) perf.record(i / 100, 8192, 1048576);
        report.put("record_100000_ms", (System.nanoTime() - begin) / 1e6);
        check(
            perf.totalAmps()
                .equals(BigInteger.valueOf(1048576L * 100000L)),
            "perf count");
        begin = System.nanoTime();
        for (int i = 0; i < 100; i++) perf.window(1000, 1200);
        report.put("window_1200_100_reads_ms", (System.nanoTime() - begin) / 1e6);
        pass("100000 million-amp records and 100 full-window reads without per-amp loops");
    }

    private void finish(String error) throws Exception {
        done = true;
        report.put("passed", error == null);
        report.put("tests", tests);
        report.put("client_launched", false);
        if (error != null) report.put("error", error);
        Files.write(
            MinecraftServer.getServer()
                .getFile("power-debug-tests.json")
                .toPath(),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        MinecraftServer.getServer()
            .initiateShutdown();
    }
}
