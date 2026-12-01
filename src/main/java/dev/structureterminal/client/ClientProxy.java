package dev.structureterminal.client;

import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.structureterminal.CommonProxy;

public final class ClientProxy extends CommonProxy {

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, net.minecraft.world.World world, int x, int y,
        int z) {
        if (id == 50) return dev.aeoptimizer.OrderOptimizer.proxy.getClientGuiElement(0, player, world, x, y, z);
        if (id >= 60 && id <= 62)
            return dev.aestoragevault.VaultMod.proxy.getClientGuiElement(id - 60, player, world, x, y, z);
        if (id == dev.structureterminal.debug.PowerDebugMenu.ID) {
            dev.structureterminal.debug.PowerDebugMenu menu = dev.structureterminal.debug.PowerDebugMenu
                .at(world, x, y, z);
            return menu == null ? null : new dev.structureterminal.client.debug.PowerDebugScreen(menu);
        }
        if (id == dev.structureterminal.wireless.WirelessMenu.ID) {
            dev.structureterminal.wireless.WirelessMenu menu = dev.structureterminal.wireless.WirelessMenu
                .at(world, player, x, y, z);
            return menu == null ? null : new dev.structureterminal.client.wireless.WirelessScreen(menu);
        }
        if (id == dev.structureterminal.projection.ProjectorMenu.ID) {
            dev.structureterminal.projection.ProjectorMenu menu = dev.structureterminal.projection.ProjectorMenu
                .at(world, x, y, z);
            return menu == null ? null : new dev.structureterminal.client.projection.ProjectorScreen(menu);
        }
        if (id == 37 && cpw.mods.fml.common.Loader.isModLoaded("BuildCraft|Builders")) {
            dev.structureterminal.bc.RangeContainer c = dev.structureterminal.bc.RangeContainer
                .at(player, world, x, y, z);
            return c == null ? null : new RangeScreen(c);
        }
        return id == dev.structureterminal.pattern.IntegratedPattern.GUI
            && dev.structureterminal.pattern.IntegratedPatternContainer.canOpen(player, x)
                ? new IntegratedPatternScreen(player, x)
                : null;
    }

    private final ConcurrentLinkedQueue<Runnable> queue = new ConcurrentLinkedQueue<Runnable>();

    private static final class PendingRipple {

        final NBTTagCompound event;
        int remaining = 30;

        PendingRipple(NBTTagCompound event) {
            this.event = event;
        }
    }

    private final java.util.ArrayDeque<PendingRipple> impacts = new java.util.ArrayDeque<>();

    private void drawPendingRipples(Minecraft mc) {
        // A transfer can deliver the impact before the destination chunk and its open-state packet.
        if (impacts.isEmpty()) return;
        if (mc.getNetHandler() == null) {
            impacts.clear();
            return;
        }
        for (java.util.Iterator<PendingRipple> it = impacts.iterator(); it.hasNext();) {
            PendingRipple pending = it.next();
            NBTTagCompound event = pending.event;
            if (mc.theWorld != null && mc.theWorld.provider.dimensionId == event.getInteger("dim")) {
                int x = event.getInteger("x"), y = event.getInteger("y"), z = event.getInteger("z");
                net.minecraft.tileentity.TileEntity tile = mc.theWorld.blockExists(x, y, z)
                    ? mc.theWorld.getTileEntity(x, y, z)
                    : null;
                if (tile instanceof dev.structureterminal.projection.ProjectorTile
                    && ((dev.structureterminal.projection.ProjectorTile) tile).open) {
                    ((dev.structureterminal.projection.ProjectorTile) tile).showRipple(event.getInteger("contact"));
                    it.remove();
                    continue;
                }
            }
            if (--pending.remaining == 0) it.remove();
        }
    }

    @Override
    public void configureModules() {
        dev.aeoptimizer.OrderOptimizer.proxy = new dev.aeoptimizer.ui.ClientProxy();
        dev.aestoragevault.VaultMod.proxy = new dev.aestoragevault.ui.ClientProxy();
    }

    @Override
    public void init() {
        dev.structureterminal.client.wireless.WirelessRenderer.register();
        ((net.minecraft.client.resources.IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(dev.structureterminal.client.projection.SceneClient.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(dev.structureterminal.client.projection.SceneClient.INSTANCE);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            dev.structureterminal.projection.ProjectorTile.class,
            new dev.structureterminal.client.projection.ProjectorRenderer());
        if (cpw.mods.fml.common.Loader.isModLoaded("BuildCraft|Builders"))
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new RangeScreen.Events());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new dev.structureterminal.client.projection.TransitEffect());
        dev.structureterminal.client.update.UpdateClient.INSTANCE.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(dev.aeoptimizer.ui.PatternHighlights.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @Override
    public void open(EntityPlayer player, int x, int y, int z, int side) {
        queue.add(
            () -> Minecraft.getMinecraft()
                .displayGuiScreen(new TerminalScreen(x, y, z, side)));
    }

    private int[] lastTarget;
    private net.minecraft.world.World targetWorld;

    @Override
    public void settings(EntityPlayer player) {
        open(player, 0, 0, 0, -1);
    }

    @Override
    public void use(EntityPlayer player, int x, int y, int z, int side, boolean build) {
        lastTarget = new int[] { x, y, z, side };
        targetWorld = player.worldObj;
        queue.add(() -> {
            if (Minecraft.getMinecraft().thePlayer != player || player.getHeldItem() == null
                || player.getHeldItem()
                    .getItem() != dev.structureterminal.StructureTerminal.item)
                return;
            try {
                dev.structureterminal.TerminalSettings settings = dev.structureterminal.TerminalSettings
                    .fromTool(player.getHeldItem());
                if (build) {
                    NBTTagCompound tag = new NBTTagCompound();
                    tag.setInteger("action", 6);
                    tag.setInteger("x", x);
                    tag.setInteger("y", y);
                    tag.setInteger("z", z);
                    tag.setInteger("side", side);
                    tag.setTag("settings", settings.write());
                    dev.structureterminal.net.TerminalNetwork.channel
                        .sendToServer(new dev.structureterminal.net.TerminalNetwork.Request(tag));
                } else {
                    dev.structureterminal.bridge.NativeBridge bridge = dev.structureterminal.bridge.NativeBridge
                        .resolve(player.worldObj, x, y, z, side);
                    if (bridge == null) return;
                    dev.structureterminal.bridge.StructureScanner.Scan scan = dev.structureterminal.bridge.AdvancedTerminalPlan
                        .create(bridge, player, settings).scan;
                    com.gtnewhorizon.structurelib.StructureLibAPI.startHinting(player.worldObj);
                    try {
                        for (dev.structureterminal.bridge.StructureScanner.Cell cell : scan.cells) {
                            cell.element.spawnHint(
                                bridge.context,
                                player.worldObj,
                                cell.x,
                                cell.y,
                                cell.z,
                                cell.advancedTrigger);
                            // The same read-only predicate used by StructureLib's native show_errors channel.
                            if (settings.channels.containsKey("show_errors") && !cell.element.couldBeValid(
                                bridge.context,
                                player.worldObj,
                                cell.x,
                                cell.y,
                                cell.z,
                                cell.advancedTrigger))
                                com.gtnewhorizon.structurelib.StructureLibAPI
                                    .markHintParticleError(player, player.worldObj, cell.x, cell.y, cell.z);
                        }
                    } finally {
                        com.gtnewhorizon.structurelib.StructureLibAPI.endHinting(player.worldObj);
                    }
                }
            } catch (RuntimeException error) {
                player.addChatComponentMessage(
                    new ChatComponentText(
                        error.getMessage() == null ? "Terminal operation failed" : error.getMessage()));
            }
        });
    }

    @Override
    public void receive(NBTTagCompound tag) {
        queue.add(() -> {
            Minecraft mc = Minecraft.getMinecraft();
            if (tag.getBoolean("powerDebug")) {
                if (mc.currentScreen instanceof dev.structureterminal.client.debug.PowerDebugScreen)
                    ((dev.structureterminal.client.debug.PowerDebugScreen) mc.currentScreen).receive(tag);
                return;
            }
            if (tag.getBoolean("wireless")) {
                if (mc.currentScreen instanceof dev.structureterminal.client.wireless.WirelessScreen)
                    ((dev.structureterminal.client.wireless.WirelessScreen) mc.currentScreen).receive(tag);
                return;
            }
            if (tag.getBoolean("portalRipple")) {
                if (impacts.size() == 64) impacts.removeFirst();
                impacts.addLast(new PendingRipple(tag));
                return;
            }
            if (tag.getBoolean("gateTravel")) {
                dev.structureterminal.client.projection.TransitEffect.begin(tag);
                return;
            }
            if (tag.getBoolean("sceneReply")) {
                dev.structureterminal.client.projection.SceneClient.INSTANCE.receive(tag);
                return;
            }
            if (tag.getBoolean("bcRange")) {
                if (mc.currentScreen instanceof RangeScreen) ((RangeScreen) mc.currentScreen).receive(tag);
                return;
            }
            if (tag.getBoolean("patternHighlight")) {
                dev.aeoptimizer.ui.PatternHighlights.INSTANCE.receive(tag);
                return;
            }
            String text = StatCollector.translateToLocalFormatted(tag.getString("key"), tag.getString("value"));
            if (mc.currentScreen instanceof TerminalScreen) ((TerminalScreen) mc.currentScreen).status = text;
            else if (mc.thePlayer != null) mc.thePlayer.addChatComponentMessage(new ChatComponentText(text));
        });
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (targetWorld != Minecraft.getMinecraft().theWorld) {
            targetWorld = null;
            lastTarget = null;
        }
        if (event.phase != TickEvent.Phase.END) return;
        for (int i = 0; i < 16; i++) {
            Runnable next = queue.poll();
            if (next == null) break;
            next.run();
        }
        drawPendingRipples(Minecraft.getMinecraft());
    }
}
