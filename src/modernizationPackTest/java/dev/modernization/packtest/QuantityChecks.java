package dev.modernization.packtest;

import static appeng.util.item.AEFluidStackType.FLUID_STACK_TYPE;
import static appeng.util.item.AEItemStackType.ITEM_STACK_TYPE;
import static net.minecraftforge.common.util.ForgeDirection.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.glodblock.github.loader.ItemAndBlockHolder;
import com.google.gson.GsonBuilder;

import appeng.api.AEApi;
import appeng.api.config.*;
import appeng.api.definitions.IBlockDefinition;
import appeng.api.implementations.ICraftingPatternItem;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.parts.IPartHost;
import appeng.api.storage.*;
import appeng.api.storage.data.*;
import appeng.api.util.AEColor;
import appeng.container.ContainerNull;
import appeng.helpers.DualityInterface;
import appeng.helpers.IInterfaceHost;
import appeng.me.cache.NetworkMonitor;
import appeng.me.storage.MEInventoryHandler;
import appeng.tile.misc.TileInterface;
import appeng.util.IterationCounter;
import appeng.util.inv.MEInventoryCrafting;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.aeoptimizer.quantity.*;
import dev.aeoptimizer.storage.ItemDualStorageBus;
import gregtech.api.util.GTUtility;

/** Real interfaces and 1/4 storage-bus subnet boundaries; synthetic cell allows controlled large type counts. */
@SuppressWarnings({ "rawtypes", "unchecked" })
public final class QuantityChecks {

    private final MinecraftServer server = MinecraftServer.getServer();
    private final WorldServer w = server.worldServerForDimension(0);
    private final int x = w.getSpawnPoint().posX, y = 110, z = w.getSpawnPoint().posZ;
    private final FakePlayer player = FakePlayerFactory.getMinecraft(w);
    private final BaseActionSource source = new BaseActionSource();
    private final TileInterface[] sender = new TileInterface[2], receiver = new TileInterface[2];
    private final IInterfaceHost[] parts = new IInterfaceHost[2];
    private final IStorageGrid[] top = new IStorageGrid[2], leaf = new IStorageGrid[2];
    private final Cells[] cells = { new Cells(), new Cells() };
    private final List<String> tests = new ArrayList<>();
    private final Map<String, Object> report = new LinkedHashMap<>();
    private final Map<String, List<Double>> timings = new TreeMap<>();
    private final IAEItemStack iron = AEItemStack.create(new ItemStack(Items.iron_ingot));
    private final IAEItemStack copper = AEItemStack.create(new ItemStack(Items.brick));
    private final IAEFluidStack water = AEFluidStack.create(new FluidStack(FluidRegistry.WATER, 1));
    private final IAEFluidStack lava = AEFluidStack.create(new FluidStack(FluidRegistry.LAVA, 1));
    private ICraftingPatternDetails pattern, other;
    private int tick, types;
    private boolean done;

    private void require(boolean ok, String text) {
        if (!ok) throw new AssertionError(text);
    }

    private void pass(String s) {
        tests.add(s);
    }

    private void block(int dx, int dy, int dz, IBlockDefinition b) {
        ItemStack s = b.maybeStack(1)
            .get();
        Block block = Block.getBlockFromItem(s.getItem());
        w.setBlock(x + dx, y + dy, z + dz, block, s.getItemDamage(), 3);
        block.onBlockPlacedBy(w, x + dx, y + dy, z + dz, player, s);
    }

    private IPartHost cable(int dx, int dz) {
        block(
            dx,
            0,
            dz,
            AEApi.instance()
                .definitions()
                .blocks()
                .multiPart());
        IPartHost host = (IPartHost) w.getTileEntity(x + dx, y, z + dz);
        host.addPart(
            AEApi.instance()
                .definitions()
                .parts()
                .cableGlass()
                .stack(AEColor.Transparent, 1),
            UNKNOWN,
            player);
        return host;
    }

    private void install(DualityInterface d) {
        d.getUpgrades()
            .setInventorySlotContents(1, null);
        require(
            d.getUpgrades()
                .isItemValidForSlot(1, new ItemStack(QuantityCard.INSTANCE)),
            "quantity card accepted");
        d.getUpgrades()
            .setInventorySlotContents(
                0,
                AEApi.instance()
                    .definitions()
                    .materials()
                    .cardAdvancedBlocking()
                    .maybeStack(1)
                    .get());
        d.getUpgrades()
            .setInventorySlotContents(1, new ItemStack(QuantityCard.INSTANCE));
    }

    private void build() throws Exception {
        for (int lane = 0; lane < 2; lane++) {
            int dz = lane * 8, links = lane == 0 ? 1 : 4;
            cable(0, dz);
            block(
                0,
                -1,
                dz,
                AEApi.instance()
                    .definitions()
                    .blocks()
                    .energyCellCreative());
            for (int n = 0; n < links; n++) {
                int dx = n * 3;
                IPartHost parent = n == 0 ? (IPartHost) w.getTileEntity(x, y, z + dz) : cable(dx, dz);
                IPartHost child = cable(dx + 1, dz);
                child.addPart(new ItemStack(ItemAndBlockHolder.FLUID_INTERFACE), WEST, player);
                parent.addPart(new ItemStack(ItemDualStorageBus.INSTANCE), EAST, player);
                block(
                    dx + 1,
                    1,
                    dz,
                    AEApi.instance()
                        .definitions()
                        .blocks()
                        .energyCellCreative());
                if (n + 1 < links) cable(dx + 2, dz);
            }
            w.setBlock(x - 1, y, z + dz, ItemAndBlockHolder.INTERFACE, 0, 3);
            receiver[lane] = (TileInterface) w.getTileEntity(x - 1, y, z + dz);
            install(receiver[lane].getInterfaceDuality());
            w.setBlock(x - 2, y, z + dz, ItemAndBlockHolder.INTERFACE, 0, 3);
            sender[lane] = (TileInterface) w.getTileEntity(x - 2, y, z + dz);
            sender[lane].setOrientation(UP, WEST);
            block(
                -3,
                0,
                dz,
                AEApi.instance()
                    .definitions()
                    .blocks()
                    .energyCellCreative());
            sender[lane].getInterfaceDuality()
                .getConfigManager()
                .putSetting(Settings.BLOCK, YesNo.YES);
            sender[lane].getInterfaceDuality()
                .getConfigManager()
                .putSetting(Settings.SMART_BLOCK, YesNo.NO);
            IPartHost front = (IPartHost) w.getTileEntity(x, y, z + dz);
            front.addPart(new ItemStack(ItemAndBlockHolder.FLUID_INTERFACE), NORTH, player);
            parts[lane] = (IInterfaceHost) front.getPart(NORTH);
            install(parts[lane].getInterfaceDuality());
        }
        net.minecraft.item.Item patternItem = null;
        for (Object candidate : net.minecraft.item.Item.itemRegistry) if (candidate.getClass()
            .getSimpleName()
            .equals("ItemFluidEncodedPattern")) patternItem = (net.minecraft.item.Item) candidate;
        require(patternItem != null, "fluid pattern item found");
        ItemStack encoded = SmartBlockingChecks.encode(
            patternItem,
            new IAEStack<?>[] { iron.copy()
                .setStackSize(64),
                water.copy()
                    .setStackSize(64) });
        pattern = ((ICraftingPatternItem) encoded.getItem()).getPatternForItem(encoded, w);
        ItemStack second = SmartBlockingChecks
            .encode(encoded.getItem(), new IAEStack<?>[] { copper.copy(), lava.copy() });
        other = ((ICraftingPatternItem) second.getItem()).getPatternForItem(second, w);
        for (TileInterface tile : sender) {
            tile.getInterfaceDuality()
                .getPatterns()
                .setInventorySlotContents(0, encoded.copy());
            tile.getInterfaceDuality()
                .getPatterns()
                .setInventorySlotContents(1, second.copy());
        }
    }

    private QuantitySettings cfg(int lane) {
        return (QuantitySettings) receiver[lane].getInterfaceDuality();
    }

    private NetworkMonitor<?> monitor(int lane, boolean fluid) {
        return (NetworkMonitor<?>) (fluid ? top[lane].getFluidInventory() : top[lane].getItemInventory());
    }

    private void connect() throws Exception {
        for (int lane = 0; lane < 2; lane++) {
            require(
                sender[lane].getProxy()
                    .isActive()
                    && receiver[lane].getProxy()
                        .isActive(),
                "powered interfaces");
            top[lane] = receiver[lane].getProxy()
                .getStorage();
            int dx = (lane == 0 ? 0 : 3) * 3 + 1;
            IInterfaceHost last = (IInterfaceHost) ((IPartHost) w.getTileEntity(x + dx, y, z + lane * 8)).getPart(WEST);
            leaf[lane] = last.getInterfaceDuality()
                .getProxy()
                .getStorage();
            require(top[lane] != leaf[lane], "distinct subnets");
            leaf[lane].registerCellProvider(cells[lane]);
            last.getInterfaceDuality()
                .getProxy()
                .getGrid()
                .postEvent(new appeng.api.networking.events.MENetworkCellArrayUpdate());
        }
    }

    private <T extends IAEStack<T>> void put(IMEInventory<T> inv, T key, long n) {
        require(
            inv.injectItems(
                key.copy()
                    .setStackSize(n),
                Actionable.MODULATE,
                source) == null,
            "insert accepted");
    }

    private <T extends IAEStack<T>> long amount(IMEInventory<T> inv, T key) {
        if (inv instanceof NetworkMonitor) inv = ((NetworkMonitor<T>) inv).getHandler();
        T found = inv.getAvailableItem(key, IterationCounter.fetchNewId());
        return found == null ? 0 : found.getStackSize();
    }

    private void empty(int lane) {
        for (boolean fluid : new boolean[] { false, true }) {
            IMEMonitor inv = fluid ? top[lane].getFluidInventory() : top[lane].getItemInventory();
            for (Object value : inv.getAvailableItems(
                inv.getStackType()
                    .createList(),
                IterationCounter.fetchNewId())) {
                IAEStack key = (IAEStack) value;
                if (key.getStackSize() > 0) inv.extractItems(key.copy(), Actionable.MODULATE, source);
            }
        }
    }

    private boolean gate(int lane) {
        return Boolean.TRUE.equals(QuantityGate.empty(receiver[lane].getInterfaceDuality()));
    }

    private boolean push(int lane, ICraftingPatternDetails p) {
        IAEStack<?>[] in = p.getAEInputs();
        MEInventoryCrafting table = new MEInventoryCrafting(new ContainerNull(), in.length, 1);
        for (int i = 0; i < in.length; i++) if (in[i] != null) table.setInventorySlotContents(i, in[i].copy());
        return sender[lane].getInterfaceDuality()
            .pushPattern(p, table);
    }

    private void correctness() throws Exception {
        long now = w.getTotalWorldTime();
        for (int lane = 0; lane < 2; lane++) {
            require(
                cfg(lane).quantityFlags() == 3 && cfg(lane).quantityItems() == 1 && cfg(lane).quantityFluids() == 1,
                "defaults");
            require(gate(lane), "empty network");
            put(top[lane].getItemInventory(), iron, 80);
            put(top[lane].getItemInventory(), copper, 80);
            cfg(lane).setQuantityLimits(1, 100, 1);
            require(!gate(lane), "sum 160 blocks");
            cfg(lane).setQuantityLimits(1 | 4, 100, 1);
            require(gate(lane), "each 80 allows");
            put(leaf[lane].getItemInventory(), iron, 20);
            require(!gate(lane), "same tick deep write reaches equality");
            top[lane].getItemInventory()
                .extractItems(
                    iron.copy()
                        .setStackSize(1),
                    Actionable.MODULATE,
                    source);
            require(gate(lane), "same tick removal permits 99");
            empty(lane);
            cfg(lane).setQuantityLimits(2, 1, 100);
            put(top[lane].getFluidInventory(), water, 80);
            put(top[lane].getFluidInventory(), lava, 80);
            require(!gate(lane), "fluid sum");
            cfg(lane).setQuantityLimits(2 | 8, 1, 100);
            require(gate(lane), "fluid each");
            put(leaf[lane].getFluidInventory(), water, 20);
            require(!gate(lane), "fluid equality at depth");
            empty(lane);
            cfg(lane).setQuantityLimits(3, 100, 100);
            put(top[lane].getItemInventory(), iron, 90);
            put(top[lane].getFluidInventory(), water, 90);
            require(gate(lane), "both below before batch");
            require(push(lane, pattern), "90 accepts batch 64");
            require(
                amount(top[lane].getItemInventory(), iron) == 154
                    && amount(top[lane].getFluidInventory(), water) == 154,
                "actual overshoot 154");
            require(!push(lane, pattern), "next same tick strict push rejected");
            require(
                !Boolean.TRUE.equals(QuantityGate.empty(parts[lane].getInterfaceDuality())),
                "second interface sees same updated stock");
            empty(lane);
            require(gate(lane), "empty immediately permits next batch");
            put(top[lane].getItemInventory(), iron, 100);
            require(!gate(lane), "AND item blocks even with empty fluid");
            cfg(lane).setQuantityLimits(2, 100, 100);
            require(gate(lane), "disabled items ignored");
            empty(lane);
            cfg(lane).setQuantityLimits(1, 1, 1);
            IAEItemStack circuit = AEItemStack.create(GTUtility.getIntegratedCircuit(1));
            put(top[lane].getItemInventory(), circuit, 1);
            require(gate(lane), "native ignored circuit");
            AdvancedBlockingMode defaultMode = AdvancedBlockingMode.DEFAULT;
            AdvancedBlockingMode alternate = Arrays.stream(AdvancedBlockingMode.values())
                .filter(v -> v != defaultMode)
                .findFirst()
                .get();
            receiver[lane].getInterfaceDuality()
                .getConfigManager()
                .putSetting(Settings.ADVANCED_BLOCKING_MODE, alternate);
            require(!gate(lane), "native count-ignored-items setting respected");
            receiver[lane].getInterfaceDuality()
                .getConfigManager()
                .putSetting(Settings.ADVANCED_BLOCKING_MODE, defaultMode);
            empty(lane);
            cfg(lane).setQuantityLimits(0, 1, 1);
            require(QuantityGate.empty(receiver[lane].getInterfaceDuality()) == null, "both disabled uses native");
            cfg(lane).setQuantityLimits(3, 1, 1);
            receiver[lane].getInterfaceDuality()
                .getUpgrades()
                .setInventorySlotContents(0, null);
            require(QuantityGate.empty(receiver[lane].getInterfaceDuality()) == null, "requires advanced card");
            install(receiver[lane].getInterfaceDuality());
            sender[lane].getInterfaceDuality()
                .getConfigManager()
                .putSetting(Settings.SMART_BLOCK, YesNo.YES);
            require(push(lane, pattern), "smart first batch");
            require(!gate(lane), "over threshold");
            require(push(lane, pattern), "smart same pattern bypasses threshold");
            require(!push(lane, other), "smart changed pattern checks threshold");
            empty(lane);
            require(push(lane, other), "changed pattern accepted after clear");
            empty(lane);
            sender[lane].getInterfaceDuality()
                .getConfigManager()
                .putSetting(Settings.SMART_BLOCK, YesNo.NO);
            require(gate(lane), "flush previous committed removals before simulation baseline");
            long[] before = QuantityIndex.reads(monitor(lane, false));
            top[lane].getItemInventory()
                .injectItems(iron.copy(), Actionable.SIMULATE, source);
            gate(lane);
            require(
                Arrays.equals(before, QuantityIndex.reads(monitor(lane, false))),
                "simulation does not dirty cache");
            pass(
                "Native strict/smart, sum/each, AND/toggles, defaults, ignore mode, same-tick writes/extracts and multiple entrances at "
                    + (lane == 0 ? 1 : 4)
                    + " subnet boundaries");
        }
        require(w.getTotalWorldTime() == now, "all functional cases in same tick");
        persistenceAndMenu();
    }

    private void persistenceAndMenu() throws Exception {
        QuantitySettings settings = cfg(0);
        settings.setQuantityLimits(13, 123, 456);
        NBTTagCompound n = new NBTTagCompound();
        receiver[0].getInterfaceDuality()
            .writeToNBT(n);
        receiver[0].getInterfaceDuality()
            .readFromNBT(n);
        require(
            settings.quantityFlags() == 13 && settings.quantityItems() == 123 && settings.quantityFluids() == 456,
            "NBT roundtrip");
        FakePlayer p = new FakePlayer(w, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "QuantityTest"));
        p.setPosition(x - 1, y, z);
        appeng.container.implementations.ContainerInterface menu = new appeng.container.implementations.ContainerInterface(
            p.inventory,
            receiver[0]);
        p.openContainer = menu;
        QuantitySettings controls = (QuantitySettings) menu;
        controls.setQuantityLimits(7, 101, 202);
        require(settings.quantityItems() == 101 && settings.quantityFlags() == 7, "container apply");
        controls.setQuantityLimits(3, 0, 1);
        controls.setQuantityLimits(16, 2, 2);
        require(settings.quantityItems() == 101, "invalid edits rejected atomically");
        p.setPosition(x + 100, y, z);
        controls.setQuantityLimits(3, 2, 2);
        require(settings.quantityItems() == 101, "distance rejected");
        p.setPosition(x - 1, y, z);
        p.openContainer = p.inventoryContainer;
        controls.setQuantityLimits(3, 2, 2);
        require(settings.quantityItems() == 101, "closed menu rejected");
        pass("Persistence and native container server validation");
    }

    private IAEItemStack named(int i) {
        ItemStack s = new ItemStack(Items.paper);
        s.setStackDisplayName("quantity-" + i);
        return AEItemStack.create(s);
    }

    private void populate(int n) throws Exception {
        types = n;
        QuantityIndex.clear();
        for (int lane = 0; lane < 2; lane++) {
            cells[lane].items.values.clear();
            cells[lane].fluids.values.clear();
            for (int i = 0; i < n; i++) cells[lane].items.injectItems(named(i), Actionable.MODULATE, source);
            for (int i = 0; i < 64; i++) {
                FluidStack f = new FluidStack(FluidRegistry.WATER, 1);
                f.tag = new NBTTagCompound();
                f.tag.setInteger("fixture", i);
                cells[lane].fluids.injectItems(AEFluidStack.create(f), Actionable.MODULATE, source);
            }
            java.lang.reflect.Method refresh = NetworkMonitor.class.getDeclaredMethod("forceUpdate");
            refresh.setAccessible(true);
            refresh.invoke(monitor(lane, false));
            refresh.invoke(monitor(lane, true));
            cfg(lane).setQuantityLimits(3, Long.MAX_VALUE, Long.MAX_VALUE);
            long begin = System.nanoTime();
            require(gate(lane), "cold large network gate");
            report.put("cold_" + n + "_hops_" + (lane == 0 ? 1 : 4) + "_ms", (System.nanoTime() - begin) / 1e6);
            require(amount(top[lane].getItemInventory(), named(n - 1)) == 1, "large cell visible through all layers");
        }
    }

    private void measure() {
        for (int lane = 0; lane < 2; lane++) {
            String label = "types_" + types + "_hops_" + (lane == 0 ? 1 : 4);
            long begin = System.nanoTime();
            for (int i = 0; i < 256; i++) require(gate(lane), "warm gate");
            sample(label + "_warm_us", (System.nanoTime() - begin) / 256000.0);
            long[] before = QuantityIndex.reads(monitor(lane, false));
            begin = System.nanoTime();
            for (int i = 0; i < 32; i++) {
                put(top[lane].getItemInventory(), iron, 1);
                require(gate(lane), "write gate");
            }
            sample(label + "_insert_and_gate_us", (System.nanoTime() - begin) / 32000.0);
            long[] after = QuantityIndex.reads(monitor(lane, false));
            require(after[0] == before[0], "no full scan for single-key writes");
            begin = System.nanoTime();
            for (int i = 0; i < 32; i++) put(top[lane].getItemInventory(), iron, 1);
            sample(label + "_insert_only_us", (System.nanoTime() - begin) / 32000.0);
            gate(lane);
            before = QuantityIndex.reads(monitor(lane, false));
            begin = System.nanoTime();
            for (int i = 0; i < 128; i++) put(leaf[lane].getItemInventory(), named(i % types), 1);
            require(gate(lane), "deep multi-key changes");
            sample(label + "_128_deep_updates_and_gate_ms", (System.nanoTime() - begin) / 1e6);
            after = QuantityIndex.reads(monitor(lane, false));
            require(after[0] == before[0] + 1 && after[1] == before[1], "multi-key burst coalesces to one snapshot");
        }
    }

    private void sample(String key, double value) {
        timings.computeIfAbsent(key, k -> new ArrayList<>())
            .add(value);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) throws Exception {
        if (event.phase != TickEvent.Phase.END || done) return;
        try {
            tick++;
            if (tick == 1) build();
            if (tick == 100) connect();
            if (tick == 160) {
                try {
                    correctness();
                } catch (Throwable failure) {
                    failure.printStackTrace();
                    report.put("functional_error", failure.toString());
                }
            }
            if (tick == 180) populate(64);
            if (tick == 220) populate(4096);
            if (tick == 260) populate(20000);
            if (tick >= 185 && tick < 205 || tick >= 225 && tick < 245 || tick >= 265 && tick < 285) measure();
            if (tick == 290) {
                pass(
                    "64/4096/20000 item types plus 64 fluid types; shared warm reads, single-key and 128 deep-key mutations across 1/4 subnet boundaries");
                finish((String) report.get("functional_error"));
            }
        } catch (Throwable e) {
            e.printStackTrace();
            finish(e.toString());
        }
    }

    private void finish(String error) throws Exception {
        done = true;
        report.put("passed", error == null);
        report.put("tests", tests);
        report.put("error", error);
        Map<String, Object> summary = new TreeMap<>();
        for (Map.Entry<String, List<Double>> e : timings.entrySet()) {
            List<Double> a = e.getValue();
            Collections.sort(a);
            summary.put(
                e.getKey(),
                Arrays.asList(a.get(a.size() / 2), a.get(Math.min(a.size() - 1, (int) (a.size() * .95)))));
        }
        report.put("timings_median_p95", summary);
        report.put("client_launched", false);
        Files.write(
            server.getFile("quantity-tests.json")
                .toPath(),
            new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(report)
                .getBytes(StandardCharsets.UTF_8));
        server.initiateShutdown();
    }

    static final class Cells implements ICellProvider {

        final Memory<IAEItemStack> items = new Memory<>(ITEM_STACK_TYPE);
        final Memory<IAEFluidStack> fluids = new Memory<>(FLUID_STACK_TYPE);
        final IMEInventoryHandler itemHandler = new MEInventoryHandler<>(items, ITEM_STACK_TYPE),
            fluidHandler = new MEInventoryHandler<>(fluids, FLUID_STACK_TYPE);

        public int getPriority() {
            return 0;
        }

        public List<IMEInventoryHandler> getCellArray(IAEStackType<?> type) {
            return type == ITEM_STACK_TYPE ? Collections.singletonList(itemHandler)
                : type == FLUID_STACK_TYPE ? Collections.singletonList(fluidHandler) : Collections.emptyList();
        }
    }

    static final class Memory<T extends IAEStack<T>> implements IMEInventory<T> {

        final IAEStackType<T> type;
        final Map<T, T> values = new HashMap<>();

        Memory(IAEStackType<T> type) {
            this.type = type;
        }

        public IAEStackType<?> getStackType() {
            return type;
        }

        public T injectItems(T in, Actionable action, BaseActionSource src) {
            T old = values.get(in);
            long amount = old == null ? 0 : old.getStackSize();
            long accepted = Math.min(in.getStackSize(), Long.MAX_VALUE - amount);
            if (action == Actionable.MODULATE && accepted > 0) values.put(
                in.copy()
                    .setStackSize(1),
                in.copy()
                    .setStackSize(amount + accepted));
            return accepted == in.getStackSize() ? null
                : in.copy()
                    .setStackSize(in.getStackSize() - accepted);
        }

        public T extractItems(T in, Actionable action, BaseActionSource src) {
            T old = values.get(in);
            if (old == null) return null;
            long count = Math.min(in.getStackSize(), old.getStackSize());
            if (action == Actionable.MODULATE) {
                long left = old.getStackSize() - count;
                if (left == 0) values.remove(in);
                else old.setStackSize(left);
            }
            return in.copy()
                .setStackSize(count);
        }

        public IItemList<T> getAvailableItems(IItemList<T> out) {
            for (T v : values.values()) out.addStorage(v);
            return out;
        }

        public T getAvailableItem(T key, int iteration) {
            T value = values.get(key);
            return value == null ? null : value.copy();
        }
    }
}
