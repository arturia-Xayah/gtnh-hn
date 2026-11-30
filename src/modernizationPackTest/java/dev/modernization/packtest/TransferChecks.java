package dev.modernization.packtest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

import com.google.gson.GsonBuilder;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.definitions.IItemDefinition;
import appeng.api.implementations.items.IAEItemPowerStorage;
import appeng.api.networking.security.PlayerSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.IMEInventory;
import appeng.me.helpers.IGridProxyable;
import appeng.tile.misc.TileSecurity;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.structureterminal.output.MixedOutputBus;
import dev.structureterminal.output.MixedOutputs;
import dev.structureterminal.transfer.TransferTool;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicTank;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusCompressed;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBusCompressed;

public final class TransferChecks {

    private final MinecraftServer server = MinecraftServer.getServer();
    private final WorldServer w = server.worldServerForDimension(0);
    private final FakePlayer p = new FakePlayer(
        w,
        new com.mojang.authlib.GameProfile(
            java.util.UUID.nameUUIDFromBytes("transfer-owner".getBytes(StandardCharsets.UTF_8)),
            "TransferOwner")) {

        @Override
        public void addChatComponentMessage(net.minecraft.util.IChatComponent message) {
            org.apache.logging.log4j.LogManager.getLogger("transfer-test")
                .info(message.getUnformattedText());
        }
    };
    private final ItemStack tool = new ItemStack(TransferTool.ITEM);
    private final List<String> results = new ArrayList<>();
    private final int x = w.getSpawnPoint().posX, y = 110, z = w.getSpawnPoint().posZ;
    private TileEntity drive, chest, station;
    private IStorageGrid grid;
    private int tick;

    private void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        results.add(message);
    }

    private TileEntity ae(IItemDefinition def, int dx, int dz) {
        ItemStack stack = def.maybeStack(1)
            .get();
        Block block = Block.getBlockFromItem(stack.getItem());
        w.setBlock(x + dx, y, z + dz, block, stack.getItemDamage(), 3);
        TileEntity te = w.getTileEntity(x + dx, y, z + dz);
        ((IGridProxyable) te).getProxy()
            .setOwner(p);
        return te;
    }

    private BaseMetaTileEntity place(ItemStack stack, int dx) {
        ((ItemBlock) stack.getItem()).placeBlockAt(stack, p, w, x + dx, y, z + 3, 1, 0, 0, 0, stack.getItemDamage());
        return (BaseMetaTileEntity) w.getTileEntity(x + dx, y, z + 3);
    }

    private BaseMetaTileEntity gt(int dx) {
        return (BaseMetaTileEntity) w.getTileEntity(x + dx, y, z + 3);
    }

    private void click(TileEntity te) {
        p.setPosition(te.xCoord + .5, te.yCoord + .5, te.zCoord + .5);
        TransferTool.ITEM.onItemUseFirst(tool, p, w, te.xCoord, te.yCoord, te.zCoord, 1, .5f, .5f, .5f);
    }

    private void setup() {
        p.capabilities.isCreativeMode = true;
        p.setSneaking(true);
        p.inventory.setInventorySlotContents(0, tool);
        appeng.api.definitions.IBlocks blocks = AEApi.instance()
            .definitions()
            .blocks();
        ae(blocks.energyCellCreative(), 0, 0);
        drive = ae(blocks.drive(), 1, 0);
        station = ae(blocks.security(), -1, 0);
        ((appeng.api.util.IOrientable) ae(blocks.wireless(), 0, 1))
            .setOrientation(ForgeDirection.SOUTH, ForgeDirection.UP);
        chest = ae(blocks.chest(), 1, 1);
        ((IInventory) drive).setInventorySlotContents(
            0,
            AEApi.instance()
                .definitions()
                .items()
                .cell64k()
                .maybeStack(1)
                .get());
        ((IInventory) drive)
            .setInventorySlotContents(1, new ItemStack(com.glodblock.github.loader.ItemAndBlockHolder.CELL1K));
        ((IInventory) drive)
            .setInventorySlotContents(2, new ItemStack(com.glodblock.github.loader.ItemAndBlockHolder.CELL1K));
        ((IInventory) chest).setInventorySlotContents(
            1,
            AEApi.instance()
                .definitions()
                .items()
                .cell1k()
                .maybeStack(1)
                .get());
        place(ItemList.Hatch_Input_Bus_LV.get(1), 0);
        place(ItemList.CompressedInputBusUMV.get(1), 1);
        place(ItemList.CompressedOutputBusLuV.get(1), 2);
        place(ItemList.Super_Tank_LV.get(1), 3);
        place(ItemList.Super_Chest_LV.get(1), 4);
        place(MixedOutputs.bus.getStackForm(1), 5);
        place(ItemList.Hatch_Input_Multi_2x2_EV.get(1), 6);
        place(ItemList.Hatch_Output_Bus_LV.get(1), 7);
        place(ItemList.Hatch_Output_LV.get(1), 8);
        place(ItemList.Hatch_Output_Bus_ME.get(1), 9);
        place(ItemList.Hatch_Output_ME.get(1), 10);
        place(ItemList.Hatch_Input_Bus_ME_Advanced.get(1), 11);
    }

    private long items(net.minecraft.item.Item item) {
        appeng.api.storage.data.IAEItemStack k = grid.getItemInventory()
            .extractItems(
                AEItemStack.create(new ItemStack(item))
                    .setStackSize(Long.MAX_VALUE),
                Actionable.SIMULATE,
                new PlayerSource(p, null));
        return k == null ? 0 : k.getStackSize();
    }

    private long fluid(Fluid f) {
        appeng.api.storage.data.IAEFluidStack k = grid.getFluidInventory()
            .extractItems(
                AEFluidStack.create(new FluidStack(f, 1))
                    .setStackSize(Long.MAX_VALUE),
                Actionable.SIMULATE,
                new PlayerSource(p, null));
        return k == null ? 0 : k.getStackSize();
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private void verify() throws Exception {
        grid = ((IGridProxyable) drive).getProxy()
            .getStorage();
        ItemStack wireless = AEApi.instance()
            .definitions()
            .items()
            .wirelessTerminal()
            .maybeStack(1)
            .get();
        String key = Long.toString(((TileSecurity) station).getSecurityKey());
        AEApi.instance()
            .registries()
            .wireless()
            .getWirelessTerminalHandler(wireless)
            .setEncryptionKey(wireless, key, "Transfer test network");
        ((IAEItemPowerStorage) wireless.getItem()).injectAEPower(wireless, 1000);
        p.inventory.setInventorySlotContents(1, wireless);

        gt(0).setInventorySlotContents(0, new ItemStack(Items.diamond, 12));
        click(gt(0));
        check(
            tool.hasTagCompound() && key.equals(
                tool.getTagCompound()
                    .getString("Network")),
            "Auto-link to the carried wireless terminal");
        check(items(Items.diamond) == 12 && gt(0).getStackInSlot(0) == null, "Ordinary GT bus moves once");
        click(gt(0));
        check(items(Items.diamond) == 12, "Empty source retry does not duplicate");
        p.inventory.setInventorySlotContents(1, null);
        ItemStack spare = new ItemStack(TransferTool.ITEM);
        p.inventory.setInventorySlotContents(0, spare);
        TransferTool.ITEM.onItemUseFirst(spare, p, w, gt(0).xCoord, gt(0).yCoord, gt(0).zCoord, 1, .5f, .5f, .5f);
        check(
            spare.hasTagCompound() && key.equals(
                spare.getTagCompound()
                    .getString("Network")),
            "Automatically discovers the sole owned in-range grid without a wireless terminal");
        p.inventory.setInventorySlotContents(0, tool);
        MTEHatchInputBusCompressed input = (MTEHatchInputBusCompressed) gt(1).getMetaTileEntity();
        input.setInventorySlotContents(0, new ItemStack(Items.emerald, 700));
        click(gt(1));
        check(
            items(Items.emerald) == 700 && input.getStorageList()
                .isEmpty(),
            "Quantum input real storage and persisted binding without wireless item");
        MTEHatchOutputBusCompressed output = (MTEHatchOutputBusCompressed) gt(2).getMetaTileEntity();
        output.storePartial(new ItemStack(Items.coal, 177), false);
        click(gt(2));
        check(
            items(Items.coal) == 177 && output.getStorageList()
                .isEmpty(),
            "Compressed output bus");
        ((MTEBasicTank) gt(3).getMetaTileEntity()).fill(new FluidStack(FluidRegistry.WATER, 5300), true);
        click(gt(3));
        check(
            fluid(FluidRegistry.WATER) == 5300 && ((MTEBasicTank) gt(3).getMetaTileEntity()).getFluidAmount() == 0,
            "Super tank conservation");
        gt(4).setInventorySlotContents(0, new ItemStack(Items.gold_ingot, 96));
        MixedOutputBus dual = (MixedOutputBus) gt(5).getMetaTileEntity();
        dual.getProvider()
            .addToCache(AEItemStack.create(new ItemStack(Items.redstone, 17)));
        dual.fluids.addToCache(AEFluidStack.create(new FluidStack(FluidRegistry.LAVA, 800)));
        click(gt(5));
        check(
            items(Items.redstone) == 17 && fluid(FluidRegistry.LAVA) == 800
                && dual.getProvider()
                    .getCachedAmount() == 0
                && dual.fluids.getCachedAmount() == 0,
            "Offline dual ME output moves both real caches");
        MTEBasicTank multi = (MTEBasicTank) gt(6).getMetaTileEntity();
        multi.fill(new FluidStack(FluidRegistry.WATER, 100), true);
        multi.fill(new FluidStack(FluidRegistry.LAVA, 250), true);
        click(gt(6));
        check(
            fluid(FluidRegistry.WATER) == 5400 && fluid(FluidRegistry.LAVA) == 1050,
            "Multi-input hatch drains separate tanks by fluid");
        IMEInventory cell = ((appeng.api.storage.IStorageMonitorable) chest).getItemInventory();
        cell.injectItems(
            AEItemStack.create(new ItemStack(Items.brick, 21)),
            Actionable.MODULATE,
            new PlayerSource(p, null));
        click(chest);
        check(
            items(Items.brick) == 21 && cell.extractItems(
                AEItemStack.create(new ItemStack(Items.brick, 21)),
                Actionable.SIMULATE,
                new PlayerSource(p, null)) == null && ((IInventory) chest).getStackInSlot(1) != null,
            "Same-grid ME chest empties its cell without reinserting into it");
    }

    private void outputsAndManualSlot() {
        gt(7).setInventorySlotContents(0, new ItemStack(Items.book, 7));
        click(gt(7));
        check(items(Items.book) == 7 && gt(7).getStackInSlot(0) == null, "Ordinary output bus");
        long initial = fluid(FluidRegistry.WATER);
        MTEBasicTank hatch = (MTEBasicTank) gt(8).getMetaTileEntity();
        hatch.setFillableStack(new FluidStack(FluidRegistry.WATER, 42));
        click(gt(8));
        check(fluid(FluidRegistry.WATER) == initial + 42 && hatch.getFluidAmount() == 0, "Ordinary output hatch");
        gregtech.common.tileentities.machines.outputme.MTEHatchOutputBusME output = (gregtech.common.tileentities.machines.outputme.MTEHatchOutputBusME) gt(
            9).getMetaTileEntity();
        output.getProvider()
            .addToCache(AEItemStack.create(new ItemStack(Items.apple, 9)));
        click(gt(9));
        check(
            items(Items.apple) == 9 && output.getProvider()
                .getCachedAmount() == 0,
            "Native ME item output cache");
        gregtech.common.tileentities.machines.outputme.MTEHatchOutputME fluidOutput = (gregtech.common.tileentities.machines.outputme.MTEHatchOutputME) gt(
            10).getMetaTileEntity();
        fluidOutput.getProvider()
            .addToCache(AEFluidStack.create(new FluidStack(FluidRegistry.WATER, 80)));
        click(gt(10));
        check(
            fluid(FluidRegistry.WATER) == initial + 122 && fluidOutput.getProvider()
                .getCachedAmount() == 0,
            "Native ME fluid output cache");
        gregtech.common.tileentities.machines.MTEHatchInputBusME manual = (gregtech.common.tileentities.machines.MTEHatchInputBusME) gt(
            11).getMetaTileEntity();
        manual.setInventorySlotContents(manual.getManualSlot(), new ItemStack(Items.feather, 3));
        manual.setSlotConfig(0, new ItemStack(Items.paper));
        click(gt(11));
        check(
            items(Items.feather) == 3 && manual.getStackInSlot(manual.getManualSlot()) == null
                && manual.getSlotConfig(0) != null
                && items(Items.paper) == 0,
            "Advanced ME input: manual stock only, configured item preserved");
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) throws Exception {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        Map<String, Object> report = new LinkedHashMap<>();
        try {
            if (tick == 1) setup();
            if (tick == 90) verify();
            if (tick != 105) return;
            outputsAndManualSlot();
            click(gt(4));
            check(items(Items.gold_ingot) == 96, "Super chest counts bulk inventory and output exactly once");
            MTEBasicTank tank = (MTEBasicTank) gt(3).getMetaTileEntity();
            tank.fill(new FluidStack(FluidRegistry.WATER, Integer.MAX_VALUE), true);
            long before = fluid(FluidRegistry.WATER), held = tank.getFluidAmount();
            click(gt(3));
            long change = fluid(FluidRegistry.WATER) - before;
            check(
                change > 0 && tank.getFluidAmount() > 0 && held - change == tank.getFluidAmount(),
                "Partially full destination leaves exact balance in the source");
            report.put("passed", true);
        } catch (Throwable t) {
            t.printStackTrace();
            report.put("passed", false);
            report.put("error", t.toString());
        }
        report.put("tests", results);
        Files.write(
            server.getFile("transfer-tests.json")
                .toPath(),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        server.initiateShutdown();
    }
}
