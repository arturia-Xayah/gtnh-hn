package dev.namespace.packtest;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.parts.IPartHost;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.aeoptimizer.network.TileOptimizer;
import dev.aestoragevault.ae.ResourceCodec;
import dev.aestoragevault.core.Resource;
import dev.aestoragevault.core.VaultStore;
import dev.aestoragevault.world.TileController;
import dev.plasmaforgepower.api.ForgePowerAccess;
import dev.plasmaforgepower.core.PowerLimit;
import dev.plasmaforgepower.core.PowerSettings;
import dev.structureterminal.debug.PowerDebugTile;
import dev.structureterminal.pattern.IntegratedPattern;
import dev.structureterminal.projection.ProjectorTile;
import dev.structureterminal.wireless.WirelessDirectory;
import dev.structureterminal.wireless.WirelessTile;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Built once, run with the real RC1 JAR, then upgraded in-place twice. No client launch. */
@Mod(
    modid = "hnnamespacechecks",
    name = "Namespace migration checks",
    version = "1",
    dependencies = "after:structureterminal;after:aeorderoptimizer;after:aestoragevault;after:gtnh-hn;required-after:gregtech")
public final class NamespaceChecks {

    private static final String[] NAMES = { "structureterminal:structure_terminal",
        "structureterminal:portal_projector", "structureterminal:wireless_cable", "structureterminal:power_debug",
        "structureterminal:me_packing_tape", "structureterminal:package", "structureterminal:me_transfer",
        "structureterminal:integrated_pattern", "aeorderoptimizer:core", "aeorderoptimizer:high_core_unit",
        "aeorderoptimizer:batch_dispatch_limit_card", "aeorderoptimizer:dual_storage_bus",
        "aeorderoptimizer:kind_limit_card", "aeorderoptimizer:subnet_quantity_limit_card", "aestoragevault:controller",
        "aestoragevault:access", "aestoragevault:output", "aestoragevault:resonance_casing" };
    private int ticks, phase = Integer.getInteger("hn.namespace.phase", 0);
    private boolean done;
    private WorldServer world;
    private FakePlayer player;
    private NBTTagCompound evidence;
    private final Map<String, Object> report = new LinkedHashMap<>();

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    private String name(String legacy) {
        return phase == 0 ? legacy : "gtnh-hn:" + legacy.substring(legacy.indexOf(':') + 1);
    }

    private Item item(String legacy) {
        return (Item) Item.itemRegistry.getObject(name(legacy));
    }

    private Block block(String legacy) {
        return (Block) Block.blockRegistry.getObject(name(legacy));
    }

    private TileEntity tile(String legacy) {
        int i = java.util.Arrays.asList(NAMES)
            .indexOf(legacy);
        return world.getTileEntity(i * 2, 100, 0);
    }

    @Mod.EventHandler
    public void start(FMLServerStartedEvent event) {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (done || e.phase != TickEvent.Phase.END) return;
        try {
            if (++ticks == 10) {
                world = MinecraftServer.getServer()
                    .worldServerForDimension(0);
                for (int x = 0; x < 4; x++) world.theChunkProviderServer.loadChunk(x, 0);
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("ea000000-0000-4000-8000-000000000077"), "NamespaceCheck"));
                player.capabilities.allowEdit = true;
                if (phase == 0) setup();
                else verify();
            }
            if (ticks == 45) finish(null);
        } catch (Throwable error) {
            error.printStackTrace();
            try {
                finish(error.toString());
            } catch (Exception fatal) {
                throw new RuntimeException(fatal);
            }
        }
    }

    private Path evidencePath() {
        return MinecraftServer.getServer()
            .getFile("namespace-evidence.nbt")
            .toPath();
    }

    private TileEntityChest chest() {
        return (TileEntityChest) world.getTileEntity(0, 100, 4);
    }

    private void setup() throws Exception {
        check(!Loader.isModLoaded("gtnh-hn"), "old JAR required for preparation");
        evidence = new NBTTagCompound();
        NBTTagList stacks = new NBTTagList();
        world.setBlock(0, 100, 4, Blocks.chest, 0, 3);
        for (int i = 0; i < NAMES.length; i++) {
            Item it = item(NAMES[i]);
            check(it != null, "old item " + NAMES[i]);
            ItemStack stack = new ItemStack(it, 1, i == 9 ? 3 : 0);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("migrationMarker", NAMES[i]);
            stack.setTagCompound(tag);
            chest().setInventorySlotContents(i, stack);
            stacks.appendTag(stack.writeToNBT(new NBTTagCompound()));
            Block b = block(NAMES[i]);
            if (b != null && b != Blocks.air) world.setBlock(i * 2, 100, 0, b, i == 9 ? 3 : 0, 3);
        }
        evidence.setTag("stacks", stacks);
        ProjectorTile portal = (ProjectorTile) tile(NAMES[1]);
        portal.frequency = "迁移_Test";
        portal.stationName = "旧存档站点";
        portal.transparency = 37;
        portal.muteTravel = true;
        portal.snapshot = true;
        portal.exitFacing = 3;
        portal.markDirty();
        WirelessTile wire = (WirelessTile) tile(NAMES[2]);
        wire.owner = player.getUniqueID()
            .toString();
        WirelessDirectory.Channel channel = WirelessDirectory.get()
            .create("private:" + wire.owner, "迁移Channel_A");
        wire.join(channel);
        wire.face(ForgeDirection.WEST);
        wire.markDirty();
        evidence.setString("channel", channel.id);
        evidence.setString("endpoint", wire.endpoint);
        PowerDebugTile load = (PowerDebugTile) tile(NAMES[3]);
        load.face(ForgeDirection.UP);
        load.enabled(true);
        TileOptimizer optimizer = (TileOptimizer) tile(NAMES[8]);
        optimizer.detailed = true;
        optimizer.autoRename = true;
        optimizer.autoEncodeRename = true;
        optimizer.outputOverflow = false;
        optimizer.markDirty();
        TileController controller = (TileController) tile(NAMES[14]);
        controller.automatic = false;
        controller.updateEntity();
        VaultStore store = controller.store();
        check(store != null, "old external store opened");
        Map<Resource, BigInteger> contents = new LinkedHashMap<>();
        for (int i = 0; i < NAMES.length; i++) contents.put(
            ResourceCodec.encode(AEItemStack.create(chest().getStackInSlot(i))),
            i == 0 ? BigInteger.ONE.shiftLeft(70) : BigInteger.valueOf(100 + i));
        contents.put(
            ResourceCodec.encode(AEFluidStack.create(new FluidStack(FluidRegistry.WATER, 1))),
            BigInteger.ONE.shiftLeft(72));
        store.absorbExact(UUID.randomUUID(), BigInteger.ONE.shiftLeft(100), contents);
        store.checkpoint();
        controller.capacity = store.capacity();
        controller.markDirty();
        evidence.setString("store", controller.id.toString());
        // A real AE storage cell containing a renamed HN item.
        ItemStack cell = AEApi.instance()
            .definitions()
            .items()
            .cell1k()
            .maybeStack(1)
            .get();
        appeng.api.storage.IMEInventoryHandler<IAEItemStack> inv = AEApi.instance()
            .registries()
            .cell()
            .getCellInventory(cell, null, StorageChannel.ITEMS);
        check(
            inv.injectItems(AEItemStack.create(new ItemStack(item(NAMES[10]), 42)), Actionable.MODULATE, null) == null,
            "old AE cell insert");
        chest().setInventorySlotContents(19, cell);
        // Real encoded pattern nested in an Integrated Pattern.
        Class<?> builder = Class.forName("com.glodblock.github.util.FluidPatternDetails");
        Item encoded = null;
        for (Object o : Item.itemRegistry) if (o.getClass()
            .getName()
            .equals("com.glodblock.github.common.item.ItemFluidEncodedPattern")) encoded = (Item) o;
        Object b = builder.getConstructor(ItemStack.class)
            .newInstance(new ItemStack(encoded));
        builder.getMethod("setInputs", IAEStack[].class)
            .invoke(b, (Object) new IAEStack[] { AEItemStack.create(new ItemStack(item(NAMES[10]), 2)) });
        builder.getMethod("setOutputs", IAEStack[].class)
            .invoke(b, (Object) new IAEStack[] { AEItemStack.create(new ItemStack(item(NAMES[11]))) });
        ItemStack nested = new ItemStack(IntegratedPattern.ITEM);
        ItemStack[] patterns = new ItemStack[36];
        patterns[35] = (ItemStack) builder.getMethod("writeToStack")
            .invoke(b);
        IntegratedPattern.write(nested, patterns);
        chest().setInventorySlotContents(20, nested);
        ItemStack cable = AEApi.instance()
            .definitions()
            .blocks()
            .multiPart()
            .maybeStack(1)
            .get();
        check(cable.tryPlaceItemIntoWorld(player, world, 0, 100, 8, 1, .5f, .5f, .5f), "cable place");
        IPartHost host = (IPartHost) world.getTileEntity(0, 100, 8);
        host.addPart(new ItemStack(item(NAMES[11])), ForgeDirection.EAST, player);
        ItemStack forge = GregTechAPI.METATILEENTITIES[1004].getStackForm(1);
        check(forge.tryPlaceItemIntoWorld(player, world, 8, 100, 8, 1, .5f, .5f, .5f), "forge place");
        IGregTechTileEntity gt = (IGregTechTileEntity) world.getTileEntity(8, 100, 8);
        gt.disableWorking();
        PowerSettings settings = new PowerSettings();
        settings.set(1, PowerLimit.ofEUt(2097152, 14));
        ((ForgePowerAccess) gt.getMetaTileEntity()).pfp$applySettings(settings);
        chest().markDirty();
        Files.write(evidencePath(), CompressedStreamTools.compress(evidence));
        report.put("prepared_items", NAMES.length);
        report.put("prepared_types", store.types());
    }

    private void verify() throws Exception {
        check(Loader.isModLoaded("gtnh-hn"), "unified mod loaded");
        for (String old : new String[] { "structureterminal", "aeorderoptimizer", "plasmaforgepower",
            "aestoragevault" }) check(!Loader.isModLoaded(old), "old mod container remains " + old);
        evidence = CompressedStreamTools
            .func_152457_a(Files.readAllBytes(evidencePath()), new net.minecraft.nbt.NBTSizeTracker(8 * 1024 * 1024));
        NBTTagList stacks = evidence.getTagList("stacks", 10);
        int tileCount = 0;
        for (int i = 0; i < NAMES.length; i++) {
            Item it = item(NAMES[i]);
            check(it != null, "new item " + NAMES[i]);
            check(name(NAMES[i]).equals(Item.itemRegistry.getNameForObject(it)), "canonical new name " + NAMES[i]);
            ItemStack actual = chest().getStackInSlot(i);
            ItemStack old = ItemStack.loadItemStackFromNBT(stacks.getCompoundTagAt(i));
            check(
                actual != null && actual.getItem() == it
                    && actual.isItemEqual(old)
                    && ItemStack.areItemStackTagsEqual(actual, old),
                "inventory/meta/NBT " + NAMES[i]);
            Block b = block(NAMES[i]);
            if (b != null && b != Blocks.air) {
                check(world.getBlock(i * 2, 100, 0) == b, "placed block " + NAMES[i]);
                TileEntity te = tile(NAMES[i]);
                if (te != null) {
                    NBTTagCompound n = new NBTTagCompound();
                    te.writeToNBT(n);
                    check(
                        n.getString("id")
                            .startsWith("gtnh-hn:"),
                        "new tile id " + n.getString("id"));
                    tileCount++;
                }
            }
        }
        ProjectorTile portal = (ProjectorTile) tile(NAMES[1]);
        check(
            "迁移_Test".equals(portal.frequency) && "旧存档站点".equals(portal.stationName)
                && portal.transparency == 37
                && portal.muteTravel
                && portal.snapshot
                && portal.exitFacing == 3,
            "portal config");
        WirelessTile wire = (WirelessTile) tile(NAMES[2]);
        check(
            wire.channel.equals(evidence.getString("channel")) && wire.endpoint.equals(evidence.getString("endpoint"))
                && wire.front == ForgeDirection.WEST,
            "wireless identity");
        check(
            "迁移Channel_A".equals(
                WirelessDirectory.get()
                    .channel(wire.channel).name),
            "directory retained");
        PowerDebugTile load = (PowerDebugTile) tile(NAMES[3]);
        check(load.enabled && load.front == ForgeDirection.UP, "debug config");
        TileOptimizer optimizer = (TileOptimizer) tile(NAMES[8]);
        check(
            optimizer.detailed && optimizer.autoRename && optimizer.autoEncodeRename && !optimizer.outputOverflow,
            "optimizer config");
        TileController controller = (TileController) tile(NAMES[14]);
        controller.updateEntity();
        VaultStore store = controller.store();
        check(
            store != null && !controller.automatic
                && controller.id.toString()
                    .equals(evidence.getString("store")),
            "same external store");
        check(
            store.capacity()
                .equals(BigInteger.ONE.shiftLeft(100)) && store.types() == 19,
            "capacity/type count");
        for (int i = 0; i < NAMES.length; i++) {
            Resource key = ResourceCodec.encode(AEItemStack.create(chest().getStackInSlot(i)));
            BigInteger expected = i == 0 ? BigInteger.ONE.shiftLeft(70) : BigInteger.valueOf(100 + i);
            check(
                store.exactAmount(key)
                    .equals(expected),
                "old external key lookup " + NAMES[i]);
            check(
                store.extract(key, 1, false) == 1 && store.insert(key, 1, false) == 1,
                "external withdraw/reinsert " + NAMES[i]);
        }
        Resource water = ResourceCodec.encode(AEFluidStack.create(new FluidStack(FluidRegistry.WATER, 1)));
        check(
            store.exactAmount(water)
                .equals(BigInteger.ONE.shiftLeft(72)),
            "BigInteger fluid retained");
        for (Resource r : store.entries()
            .keySet())
            check(
                ResourceCodec.encode(ResourceCodec.decode(r))
                    .equals(r),
                "canonical external identity stable");
        store.checkpoint();
        appeng.api.storage.IMEInventoryHandler<IAEItemStack> inv = AEApi.instance()
            .registries()
            .cell()
            .getCellInventory(chest().getStackInSlot(19), null, StorageChannel.ITEMS);
        IAEItemStack extracted = inv
            .extractItems(AEItemStack.create(new ItemStack(item(NAMES[10]), 42)), Actionable.SIMULATE, null);
        check(extracted != null && extracted.getStackSize() == 42, "AE storage cell contents");
        ItemStack pattern = IntegratedPattern.read(chest().getStackInSlot(20))[35];
        appeng.api.networking.crafting.ICraftingPatternDetails details = IntegratedPattern.details(pattern, world);
        check(
            details != null && details.getInputs()[0].getItem() == item(NAMES[10])
                && details.getOutputs()[0].getItem() == item(NAMES[11]),
            "integrated pattern ingredients");
        IPartHost host = (IPartHost) world.getTileEntity(0, 100, 8);
        check(
            host.getPart(ForgeDirection.EAST) != null && host.getPart(ForgeDirection.EAST)
                .getClass()
                .getName()
                .equals("dev.aeoptimizer.storage.DualStorageBus"),
            "AE saved cable part");
        ForgePowerAccess forge = (ForgePowerAccess) ((IGregTechTileEntity) world.getTileEntity(8, 100, 8))
            .getMetaTileEntity();
        check(
            forge.pfp$getSettings()
                .get(1)
                .eut() == 2097152,
            "forge power settings");
        check(dev.structureterminal.TerminalConfig.reach == 13, "legacy configuration retained");
        check(
            dev.structureterminal.StructureTerminal.proxy.getServerGuiElement(50, player, world, 16, 100, 0) != null,
            "optimizer GUI route");
        check(
            dev.structureterminal.StructureTerminal.proxy.getServerGuiElement(60, player, world, 28, 100, 0) != null,
            "vault GUI route");
        report.put("items_preserved", 18);
        report.put("tile_entities_preserved", tileCount);
        report.put("external_types", store.types());
        report.put(
            "big_integer_capacity",
            store.capacity()
                .toString());
        report.put("native_ae_cell", true);
        report.put("integrated_pattern", true);
        report.put("ae_cable_part", true);
        report.put("forge_settings", true);
        report.put("legacy_config", true);
        report.put("gui_routes", true);
    }

    private void finish(String error) throws Exception {
        done = true;
        report.put("phase", phase);
        report.put("passed", error == null);
        report.put("client_launched", false);
        if (error != null) report.put("error", error);
        Files.write(
            MinecraftServer.getServer()
                .getFile("namespace-phase-" + phase + ".json")
                .toPath(),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        MinecraftServer.getServer()
            .initiateShutdown();
    }
}
