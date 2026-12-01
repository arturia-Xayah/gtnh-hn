package dev.modernization.packtest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.structureterminal.wireless.WirelessBlock;
import dev.structureterminal.wireless.WirelessDirectory;
import dev.structureterminal.wireless.WirelessTeams;
import dev.structureterminal.wireless.WirelessTile;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.TeamType;
import serverutils.lib.data.Universe;

/** Actual GTNH server, without an AE grid; staged native GT source/sink and persistence checks. */
public final class WirelessChecks {

    private int tick;
    private boolean done;
    private final boolean restart = Files.exists(Paths.get("wireless-restart-marker.json"));
    private final List<String> tests = new ArrayList<>();
    private final Map<String, Object> report = new LinkedHashMap<>();
    private WorldServer world, personal;
    private FakePlayer player;
    private WirelessTile input, a, b, duplicate, nativeIn, nativeOut;
    private Sink sa, sb;
    private IGregTechTileEntity dynamo, hatch;
    private WirelessDirectory data;
    private String scope;

    public WirelessChecks() {
        GameRegistry.registerTileEntity(Sink.class, "hn_wireless_test_sink");
    }

    private void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private void pass(String message) {
        tests.add(message);
    }

    private WirelessTile place(WorldServer w, int x, int z, boolean in) {
        w.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        w.setBlock(x, 100, z, WirelessBlock.INSTANCE, 0, 3);
        WirelessTile t = (WirelessTile) w.getTileEntity(x, 100, z);
        require(t != null, "place " + x);
        t.owner = player.getUniqueID()
            .toString();
        t.input = in;
        t.face(ForgeDirection.EAST);
        t.updateEntity();
        return t;
    }

    private Sink sink(WorldServer w, int x, int z, long cap) {
        w.setBlock(x, 100, z, Blocks.chest, 0, 3);
        Sink s = new Sink();
        s.capacity = cap;
        w.setTileEntity(x, 100, z, s);
        return s;
    }

    private IGregTechTileEntity gt(ItemStack stack, int x, int z, ForgeDirection facing) {
        world.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        require(
            ((ItemBlock) stack.getItem())
                .placeBlockAt(stack, player, world, x, 100, z, 1, 0, 0, 0, stack.getItemDamage()),
            "GT place");
        IGregTechTileEntity t = (IGregTechTileEntity) world.getTileEntity(x, 100, z);
        t.setFrontFacing(facing);
        return t;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (done || event.phase != TickEvent.Phase.END) return;
        try {
            tick++;
            if (tick == 1) {
                if (restart) restartSetup();
                else setup();
            }
            if (tick == 80) {
                require(hatch.getStoredEU() > 0, "Native dynamo -> wireless -> native hatch delivers EU");
                pass("Native GT dynamo and energy hatch transfer without any AE grid");
                if (restart) restartChecks();
                else run();
                finish(null);
            }
        } catch (Throwable failure) {
            failure.printStackTrace();
            try {
                finish(failure.toString());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    private void setup() throws Exception {
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        player = new FakePlayer(
            world,
            new GameProfile(UUID.fromString("0f000000-0000-0000-0000-000000000001"), "WirelessTest"));
        data = WirelessDirectory.get();
        scope = WirelessTeams.personal(player);
        input = place(world, 0, 0, true);
        a = place(world, 4, 0, false);
        b = place(world, 8, 0, false);
        duplicate = place(world, 12, 0, true);
        sa = sink(world, 5, 0, 3);
        sb = sink(world, 9, 0, 5);
        WirelessDirectory.Channel c = data.create(scope, "主电网_A01");
        input.join(c);
        a.join(c);
        b.join(c);
        duplicate.join(c);
        nativeIn = place(world, 32, 0, true);
        nativeOut = place(world, 40, 0, false);
        dynamo = gt(ItemList.Hatch_Dynamo_IV.get(1), 33, 0, ForgeDirection.WEST);
        hatch = gt(ItemList.Hatch_Energy_IV.get(1), 41, 0, ForgeDirection.WEST);
        WirelessDirectory.Channel nativeChannel = data.create(scope, "native");
        nativeIn.join(nativeChannel);
        nativeOut.join(nativeChannel);
        ((gregtech.api.metatileentity.MetaTileEntity) dynamo.getMetaTileEntity()).setEUVar(200000);
        Class<?> config = Class.forName("me.eigenraven.personalspace.world.DimensionConfig");
        Object cfg = config.newInstance();
        int dim = (Integer) config.getMethod("nextFreeDimId")
            .invoke(null);
        config.getMethod("registerWithDimensionManager", int.class, boolean.class)
            .invoke(cfg, dim, false);
        DimensionManager.initDimension(dim);
        personal = DimensionManager.getWorld(dim);
    }

    private void run() throws Exception {
        require("conflict".equals(duplicate.status()), "Later input must conflict");
        require(duplicate.injectEnergyUnits(ForgeDirection.EAST, 100, 10) == 0, "Conflicting input rejects EU");
        require(input.injectEnergyUnits(ForgeDirection.WEST, 100, 10) == 0, "Wrong face rejects EU");
        long used = input.injectEnergyUnits(ForgeDirection.EAST, 100, 10);
        require(
            used == 8 && sa.amps == 3 && sb.amps == 5 && sa.voltage == 95 && sb.voltage == 95,
            "3+5 amps, 5 percent loss, two unused remain upstream: " + used);
        require(input.injectEnergyUnits(ForgeDirection.EAST, 100, 10) == 0, "Full sinks reject without consuming");
        pass("Single face, one input/multiple outputs, sequential 3+5 A, correct loss and upstream accounting");
        pass("Second input is disabled with conflict status");
        WirelessDirectory.Channel c = data.channel(input.channel);
        data.rename(c, "重命名_B02");
        require(input.channel.equals(c.id), "Rename keeps identity");
        input.onChunkUnload();
        require("conflict".equals(duplicate.status()), "Offline winner still reserves input");
        require("offline".equals(a.status()), "Offline input visible");
        input.validate();
        input.updateEntity();
        require("conflict".equals(duplicate.status()), "Reload preserves winner");
        input.mode(false);
        require(!"conflict".equals(duplicate.status()), "Oldest waiting input promoted after mode change");
        input.mode(true);
        require("conflict".equals(input.status()), "Switching back joins after existing winner");
        duplicate.leave();
        require(!"conflict".equals(input.status()), "Leaving winner promotes next input");
        pass("Rename, offline reservation, reload, mode changes and input promotion");
        NBTTagCompound saved = new NBTTagCompound();
        data.writeToNBT(saved);
        WirelessDirectory restored = new WirelessDirectory("test");
        restored.readFromNBT(saved);
        require(restored.channel(c.id).winner.equals(input.endpoint), "Persisted winner");
        require(restored.channel(c.id).name.equals("重命名_B02"), "Persisted Chinese name");
        pass("Directory NBT round-trip retains identities, names and winner order");
        WirelessTile remote = place(personal, 0, 0, false);
        Sink sr = sink(personal, 1, 0, 2);
        remote.join(c);
        require(
            input.injectEnergyUnits(ForgeDirection.EAST, 100, 2) == 2 && sr.amps == 2,
            "Cross-dimension forwarding");
        remote.onChunkUnload();
        sr.amps = 0;
        require(input.injectEnergyUnits(ForgeDirection.EAST, 100, 2) == 0, "Unloaded endpoint not used");
        remote.validate();
        remote.updateEntity();
        require(input.injectEnergyUnits(ForgeDirection.EAST, 100, 2) == 2, "Reattached endpoint recovers");
        pass("Real PersonalSpace output, unload rejection and recovery");
        details();
        team();
        loop();
        data.delete(c);
        require("deleted".equals(input.status()), "Delete disconnects endpoints");
        WirelessDirectory.Channel fresh = data.create(scope, "重命名_B02");
        require(
            !fresh.id.equals(c.id) && input.injectEnergyUnits(ForgeDirection.EAST, 100, 1) == 0,
            "Recreating name cannot reconnect old endpoints");
        pass("Delete/recreate same channel name never reuses old wiring");
        WirelessDirectory.Channel reservation = data.create(scope, "reservation");
        input.join(reservation);
        duplicate.join(reservation);
        Map<String, String> marker = new LinkedHashMap<>();
        marker.put("input", nativeIn.endpoint);
        marker.put("channel", nativeIn.channel);
        marker.put("winner", input.endpoint);
        marker.put("reservation", reservation.id);
        Files.write(
            Paths.get("wireless-restart-marker.json"),
            new GsonBuilder().create()
                .toJson(marker)
                .getBytes(StandardCharsets.UTF_8));
        data.markDirty();
    }

    private void details() throws Exception {
        player.setPosition(input.xCoord + .5, input.yCoord + .5, input.zCoord + .5);
        player.getEntityData()
            .setBoolean("hnWirelessTeamPage", true);
        dev.structureterminal.wireless.WirelessMenu teamMenu = dev.structureterminal.wireless.WirelessMenu
            .at(world, player, input.xCoord, input.yCoord, input.zCoord);
        require(
            teamMenu.snapshot(player)
                .getBoolean("teamPage"),
            "Reopened menu remembers team tab");
        player.getEntityData()
            .setBoolean("hnWirelessTeamPage", false);
        dev.structureterminal.wireless.WirelessMenu menu = dev.structureterminal.wireless.WirelessMenu
            .at(world, player, input.xCoord, input.yCoord, input.zCoord);
        java.lang.reflect.Field detail = menu.getClass()
            .getDeclaredField("detail");
        detail.setAccessible(true);
        detail.set(menu, input.channel);
        NBTTagCompound state = menu.snapshot(player);
        require(
            state.getString("detail")
                .equals(input.channel),
            "details selected");
        net.minecraft.nbt.NBTTagList rows = state.getTagList("endpoints", 10);
        require(
            rows.tagCount() > 0 && rows.tagCount() <= dev.structureterminal.wireless.WirelessMenu.ENDPOINT_ROWS,
            "bounded endpoint page");
        boolean inputStats = false;
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound row = rows.getCompoundTagAt(i);
            if (row.getString("id")
                .equals(input.endpoint)) {
                inputStats = row.getDouble("eu5") > 0 && row.getDouble("amps5") > 0;
                require(
                    row.getInteger("x") == input.xCoord && row.getInteger("dim") == world.provider.dimensionId,
                    "endpoint address");
            }
        }
        require(inputStats, "accepted transfers present in traffic windows");
        NBTTagCompound info = new dev.structureterminal.wireless.WirelessWaila()
            .getNBTData(player, input, new NBTTagCompound(), world, input.xCoord, input.yCoord, input.zCoord);
        require(
            info.getCompoundTag("hnWirelessInfo")
                .getString("name")
                .equals(data.channel(input.channel).name),
            "WAILA readable channel name");
        if (cpw.mods.fml.common.Loader.isModLoaded("OmniOcularUnofficial")) {
            Object provider = Class.forName("me.exz.omniocular.waila.TileEntityHandler")
                .newInstance();
            info = (NBTTagCompound) provider.getClass()
                .getMethod(
                    "getNBTData",
                    net.minecraft.entity.player.EntityPlayerMP.class,
                    net.minecraft.tileentity.TileEntity.class,
                    NBTTagCompound.class,
                    net.minecraft.world.World.class,
                    int.class,
                    int.class,
                    int.class)
                .invoke(provider, player, input, info, world, input.xCoord, input.yCoord, input.zCoord);
            require(
                info.getCompoundTag("hnWirelessInfo")
                    .getString("name")
                    .equals(data.channel(input.channel).name),
                "actual OmniOcular provider preserves channel");
            pass("Actual OmniOcular-Unofﬁcial provider preserves wireless information");
        }
        // OmniOcular's provider calls writeToNBT on the same tag; it must preserve the shared tooltip data.
        input.writeToNBT(info);
        require(
            info.getCompoundTag("hnWirelessInfo")
                .hasKey("status"),
            "OmniOcular NBT collection preserves HN data");
        FakePlayer outsider = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "Outsider"));
        require(
            !input.information(outsider)
                .getBoolean("permitted"),
            "private channel name is not revealed to outsiders");
        pass(
            "Remembered tab, bounded endpoint details, coordinates, traffic, WAILA/OmniOcular shared data and permissions");
    }

    private void restartSetup() throws Exception {
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        world.theChunkProviderServer.loadChunk(2, 0);
        world.theChunkProviderServer.loadChunk(0, 0);
        data = WirelessDirectory.get();
        nativeIn = (WirelessTile) world.getTileEntity(32, 100, 0);
        nativeOut = (WirelessTile) world.getTileEntity(40, 100, 0);
        input = (WirelessTile) world.getTileEntity(0, 100, 0);
        duplicate = (WirelessTile) world.getTileEntity(12, 100, 0);
        require(
            nativeIn != null && nativeOut != null && input != null && duplicate != null,
            "World endpoints persisted");
        dynamo = (IGregTechTileEntity) world.getTileEntity(33, 100, 0);
        hatch = (IGregTechTileEntity) world.getTileEntity(41, 100, 0);
        ((gregtech.api.metatileentity.MetaTileEntity) hatch.getMetaTileEntity()).setEUVar(0);
        ((gregtech.api.metatileentity.MetaTileEntity) dynamo.getMetaTileEntity()).setEUVar(200000);
    }

    private void restartChecks() throws Exception {
        com.google.gson.JsonObject marker = new com.google.gson.JsonParser()
            .parse(new String(Files.readAllBytes(Paths.get("wireless-restart-marker.json")), StandardCharsets.UTF_8))
            .getAsJsonObject();
        require(
            nativeIn.endpoint.equals(
                marker.get("input")
                    .getAsString()),
            "Persistent endpoint UUID");
        require(
            nativeIn.channel.equals(
                marker.get("channel")
                    .getAsString()),
            "Persistent selected channel");
        require(
            data.channel(
                marker.get("reservation")
                    .getAsString()).winner.equals(
                        marker.get("winner")
                            .getAsString()),
            "Winner survives full restart");
        require("conflict".equals(duplicate.status()), "Later input still disabled after restart");
        require(
            nativeIn.input && !nativeOut.input
                && nativeIn.front == ForgeDirection.EAST
                && nativeOut.front == ForgeDirection.EAST,
            "Mode and facing survive restart");
        pass("Full process restart preserves endpoints, mode, facing, channel and first-input reservation");
    }

    private void team() {
        Universe u = Universe.get();
        ForgePlayer owner = new ForgePlayer(u, player.getGameProfile());
        u.players.put(player.getUniqueID(), owner);
        ForgeTeam team = new ForgeTeam(u, u.generateTeamUID((short) 100), "hn_wireless_test", TeamType.PLAYER);
        u.addTeam(team);
        team.owner = owner;
        team.forceAddMember(owner);
        String domain = WirelessTeams.team(player);
        require(domain.startsWith("t:"), "Team domain registered");
        FakePlayer second = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "WirelessFriend"));
        ForgePlayer member = new ForgePlayer(u, second.getGameProfile());
        u.players.put(second.getUniqueID(), member);
        team.forceAddMember(member);
        require(domain.equals(WirelessTeams.team(second)), "Teammates share domain");
        WirelessDirectory.Channel c = data.create(domain, "native");
        require(!c.id.equals(nativeIn.channel), "Private/team same name isolated");
        WirelessTile t = place(world, 64, 0, true);
        t.join(c);
        team.setTitle("改名队伍");
        require(domain.equals(WirelessTeams.team(player)), "Team title does not affect identity");
        team.removeMember(member);
        require(!t.permitted(second) && t.permitted(player), "Leaving team revokes access, doesn't move block");
        NBTTagCompound teamNbt = team.serializeNBT();
        ForgeTeam reloaded = new ForgeTeam(u, team.getUID(), team.getId(), TeamType.PLAYER);
        reloaded.deserializeNBT(teamNbt);
        require(
            teamNbt.getCompoundTag("Data")
                .equals(
                    reloaded.serializeNBT()
                        .getCompoundTag("Data")),
            "Team domain persisted in SU data");
        u.removeTeam(team);
        require(!WirelessTeams.active(domain), "Deleted team inactive");
        require(t.injectEnergyUnits(ForgeDirection.EAST, 100, 1) == 0, "Deleted team cannot transfer");
        pass("ServerUtilities teammates, private/team isolation, rename, leave, persistent domain, team deletion");
    }

    private void loop() {
        WirelessTile ai = place(world, 80, 0, true), ao = place(world, 84, 0, false);
        WirelessTile bi = place(world, 85, 0, true), bo = place(world, 79, 0, false);
        ai.face(ForgeDirection.WEST);
        bi.face(ForgeDirection.WEST);
        WirelessDirectory.Channel ca = data.create(scope, "loopA"), cb = data.create(scope, "loopB");
        ai.join(ca);
        ao.join(ca);
        bi.join(cb);
        bo.join(cb);
        require(ai.injectEnergyUnits(ForgeDirection.WEST, 100, 10) == 0, "Cycle returns zero without recursion");
        pass("Physical loop across two wireless channels rejects cyclic transfer");
    }

    private void finish(String error) throws Exception {
        done = true;
        report.put("passed", error == null);
        report.put("tests", tests);
        report.put("error", error);
        report.put("client_launched", false);
        report.put("ae_network_required", false);
        Files.write(
            Paths.get(restart ? "wireless-restart-tests.json" : "wireless-tests.json"),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        MinecraftServer.getServer()
            .initiateShutdown();
    }

    public static final class Sink extends net.minecraft.tileentity.TileEntityChest implements IEnergyConnected {

        public long capacity, amps, voltage;

        public long injectEnergyUnits(ForgeDirection side, long v, long a) {
            if (!inputEnergyFrom(side)) return 0;
            long accepted = Math.max(0, Math.min(a, capacity - amps));
            amps += accepted;
            voltage = v;
            return accepted;
        }

        public boolean inputEnergyFrom(ForgeDirection side) {
            return side == ForgeDirection.WEST;
        }

        public boolean outputsEnergyTo(ForgeDirection side) {
            return false;
        }

        public byte getColorization() {
            return -1;
        }

        public byte setColorization(byte c) {
            return -1;
        }
    }
}
