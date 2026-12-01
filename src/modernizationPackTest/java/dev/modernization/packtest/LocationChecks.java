package dev.modernization.packtest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;

import appeng.api.AEApi;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.PlayerSource;
import appeng.api.parts.IPartHost;
import appeng.api.storage.data.IAEStack;
import appeng.api.util.AEColor;
import appeng.crafting.v2.CraftingContext;
import appeng.helpers.IInterfaceHost;
import appeng.me.cache.CraftingGridCache;
import appeng.util.item.AEItemStack;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.aeoptimizer.planning.PatternLocations;

public final class LocationChecks {

    int tick;
    final List<Object> results = new ArrayList<>();
    final List<WorldServer> worlds = new ArrayList<>();

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) throws Exception {
        if (e.phase != TickEvent.Phase.END) return;
        try {
            if (++tick == 1) {
                worlds.add(
                    MinecraftServer.getServer()
                        .worldServerForDimension(0));
                Class<?> c = Class.forName("me.eigenraven.personalspace.world.DimensionConfig");
                Object config = c.newInstance();
                int dim = (Integer) c.getMethod("nextFreeDimId")
                    .invoke(null);
                c.getMethod("registerWithDimensionManager", int.class, boolean.class)
                    .invoke(config, dim, false);
                DimensionManager.initDimension(dim);
                worlds.add(DimensionManager.getWorld(dim));
                for (WorldServer w : worlds) for (int kind = 0; kind < 4; kind++) place(w, kind);
            }
            if (tick == 100) {
                for (WorldServer w : worlds) for (int kind = 0; kind < 4; kind++) verify(w, kind);
                finish(null);
            }
        } catch (Throwable t) {
            t.printStackTrace();
            finish(t.toString());
        }
    }

    void place(WorldServer w, int kind) throws Exception {
        int x = kind * 16;
        w.theChunkProviderServer.loadChunk(x >> 4, 0);
        Block power = AEApi.instance()
            .definitions()
            .blocks()
            .energyCellCreative()
            .maybeBlock()
            .get();
        w.setBlock(x, 100, 0, power, 0, 3);
        if (kind < 2) {
            Block block = kind == 0 ? GameRegistry.findBlock("ae2fc", "fluid_interface")
                : AEApi.instance()
                    .definitions()
                    .blocks()
                    .iface()
                    .maybeBlock()
                    .get();
            w.setBlock(x + 1, 100, 0, block, 0, 3);
        } else {
            w.setBlock(
                x + 1,
                100,
                0,
                AEApi.instance()
                    .definitions()
                    .blocks()
                    .multiPart()
                    .maybeBlock()
                    .get(),
                0,
                3);
            IPartHost host = (IPartHost) w.getTileEntity(x + 1, 100, 0);
            FakePlayer player = new FakePlayer(w, new GameProfile(UUID.randomUUID(), "Fixture"));
            host.addPart(
                AEApi.instance()
                    .definitions()
                    .parts()
                    .cableGlass()
                    .stack(AEColor.Transparent, 1),
                ForgeDirection.UNKNOWN,
                player);
            host.addPart(
                kind == 2 ? new ItemStack(GameRegistry.findItem("ae2fc", "part_fluid_interface"))
                    : AEApi.instance()
                        .definitions()
                        .parts()
                        .iface()
                        .maybeStack(1)
                        .get(),
                ForgeDirection.NORTH,
                player);
        }
        IInterfaceHost t = host(w, kind);
        if (t == null) throw new AssertionError(
            "Missing interface dim=" + w.provider.dimensionId
                + " kind="
                + kind
                + " block="
                + w.getBlock(x + 1, 100, 0));
        Item encoded = null;
        for (Object o : Item.itemRegistry) if (o.getClass()
            .getName()
            .equals("com.glodblock.github.common.item.ItemFluidEncodedPattern")) encoded = (Item) o;
        ItemStack helmet = GameRegistry.findItemStack("Avaritia", "Infinity_Helm", 1);
        if (helmet == null) throw new AssertionError("helmet registry");
        for (int i = 0; i < 2; i++) {
            Class<?> cls = Class.forName("com.glodblock.github.util.FluidPatternDetails");
            Object b = cls.getConstructor(ItemStack.class)
                .newInstance(new ItemStack(encoded));
            cls.getMethod("setInputs", IAEStack[].class)
                .invoke(
                    b,
                    (Object) new IAEStack[] {
                        AEItemStack.create(new ItemStack(i == 0 ? Items.gold_ingot : Items.iron_ingot)) });
            cls.getMethod("setOutputs", IAEStack[].class)
                .invoke(b, (Object) new IAEStack[] { AEItemStack.create(helmet) });
            t.getInterfaceDuality()
                .getPatterns()
                .setInventorySlotContents(
                    i,
                    (ItemStack) cls.getMethod("writeToStack")
                        .invoke(b));
        }
    }

    IInterfaceHost host(WorldServer w, int kind) {
        Object tile = w.getTileEntity(kind * 16 + 1, 100, 0);
        return (IInterfaceHost) (kind < 2 ? tile : ((IPartHost) tile).getPart(ForgeDirection.NORTH));
    }

    void verify(WorldServer w, int kind) throws Exception {
        IInterfaceHost t = host(w, kind);
        List<IChatComponent> chat = new ArrayList<>();
        FakePlayer p = new FakePlayer(w, new GameProfile(UUID.randomUUID(), "LocationTest")) {

            @Override
            public void addChatMessage(IChatComponent m) {
                chat.add(m);
            }
        };
        CraftingContext context = new CraftingContext(
            w,
            t.getInterfaceDuality()
                .getProxy()
                .getGrid(),
            new PlayerSource(p, null));
        List<ICraftingPatternDetails> patterns = context
            .getPrecisePatternsFor(AEItemStack.create(GameRegistry.findItemStack("Avaritia", "Infinity_Helm", 1)));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("dimension", w.provider.dimensionId);
        row.put(
            "interface",
            t.getClass()
                .getName());
        row.put(
            "legacyTileIsNull",
            t.getInterfaceDuality()
                .getTile() == null);
        row.put(
            "provider",
            w.provider.getClass()
                .getName());
        row.put("patterns", patterns.size());
        List<String> media = new ArrayList<>();
        for (ICraftingPatternDetails pattern : patterns)
            for (ICraftingMedium m : ((CraftingGridCache) context.craftingGrid).getMediums(pattern)) media.add(
                m.getClass()
                    .getName());
        row.put("mediums", media);
        String cmd = PatternLocations.remember(p, "Infinity Helmet", patterns, context);
        java.lang.reflect.Field f = PatternLocations.class.getDeclaredField("RECORDS");
        f.setAccessible(true);
        Object record = ((Map) ((Map) f.get(null)).get(p.getUniqueID())).get(cmd.substring("/aeolocate ".length()));
        java.lang.reflect.Field lf = record.getClass()
            .getDeclaredField("locations");
        lf.setAccessible(true);
        NBTTagList list = (NBTTagList) lf.get(record);
        row.put("locations", list.toString());
        results.add(row);
        if (patterns.size() != 2 || list.tagCount() != 1
            || list.getCompoundTagAt(0)
                .getInteger("dim") != w.provider.dimensionId
            || list.getCompoundTagAt(0)
                .getInteger("x") != kind * 16 + 1)
            throw new AssertionError(row.toString());
        new dev.aeoptimizer.planning.StrictCraftingJob<>(
            w,
            t.getInterfaceDuality()
                .getProxy()
                .getGrid(),
            new PlayerSource(p, null),
            AEItemStack.create(GameRegistry.findItemStack("Avaritia", "Infinity_Helm", 1)),
            appeng.api.config.CraftingMode.STANDARD,
            null,
            true).simulateFor(100);
        if (chat.size() != 1) throw new AssertionError("Expected one alternatives message, got " + chat.size());
        new dev.aeoptimizer.planning.StrictCraftingJob<>(
            w,
            t.getInterfaceDuality()
                .getProxy()
                .getGrid(),
            new PlayerSource(p, null),
            AEItemStack.create(GameRegistry.findItemStack("Avaritia", "Infinity_Helm", 1)),
            appeng.api.config.CraftingMode.STANDARD,
            null,
            true).simulateFor(100);
        if (chat.size() != 1) throw new AssertionError("Repeated preview duplicated alternatives message");
        row.put("duplicate_preview_messages", chat.size());
        Map records = (Map) ((Map) f.get(null)).get(p.getUniqueID());
        if (records.size() != 2) throw new AssertionError("Expected real job report token: " + records.size());
        for (Object value : records.values()) {
            NBTTagList points = (NBTTagList) lf.get(value);
            if (points.tagCount() != 1 || points.getCompoundTagAt(0)
                .getInteger("dim") != w.provider.dimensionId
                || points.getCompoundTagAt(0)
                    .getInteger("x") != kind * 16 + 1)
                throw new AssertionError("Job report location: " + points);
        }
        row.put(
            "report",
            chat.get(0)
                .getUnformattedText());
    }

    void finish(String error) throws Exception {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("passed", error == null);
        report.put("tests", results);
        report.put("error", error);
        Files.write(
            Paths.get("location-tests.json"),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        tick = 1000;
        MinecraftServer.getServer()
            .initiateShutdown();
    }
}
