package dev.structureterminal.wireless;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import serverutils.events.team.ForgeTeamDataEvent;
import serverutils.events.team.ForgeTeamDeletedEvent;
import serverutils.events.team.ForgeTeamLoadedEvent;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.NBTDataStorage;
import serverutils.lib.data.Universe;

/** Optional ServerUtilities bridge. Never queried on each EU packet. */
public final class WirelessTeams {

    private static final String KEY = "hn_wireless_domain";
    private static final Set<String> ACTIVE = new HashSet<>();

    private WirelessTeams() {}

    public static void init() {
        if (Loader.isModLoaded("serverutilities")) MinecraftForge.EVENT_BUS.register(new Events());
    }

    public static String personal(EntityPlayer player) {
        return "p:" + player.getUniqueID();
    }

    public static String team(EntityPlayer player) {
        if (!Loader.isModLoaded("serverutilities") || !Universe.loaded()) return "";
        ForgePlayer p = Universe.get()
            .getPlayer(player.getUniqueID());
        if (p == null || !p.hasTeam()
            || Universe.get()
                .getTeam(p.team.getUID()) != p.team)
            return "";
        return identity(p.team);
    }

    public static String teamName(EntityPlayer player) {
        if (team(player).isEmpty()) return "";
        return Universe.get()
            .getPlayer(player.getUniqueID()).team.getTitle()
                .getUnformattedText();
    }

    public static boolean active(String domain) {
        return domain.startsWith("p:") || ACTIVE.contains(domain);
    }

    public static boolean allowed(EntityPlayer player, String domain) {
        return domain.equals(personal(player)) || (!domain.isEmpty() && domain.equals(team(player)));
    }

    public static void clear() {
        ACTIVE.clear();
    }

    private static String identity(ForgeTeam team) {
        Domain data = (Domain) team.getData()
            .getRaw(KEY);
        if (data == null) return "";
        if (data.id.isEmpty()) {
            data.id = UUID.randomUUID()
                .toString();
            team.markDirty();
        }
        String domain = "t:" + data.id;
        ACTIVE.add(domain);
        return domain;
    }

    public static final class Domain implements NBTDataStorage.Data {

        String id = "";

        public String getId() {
            return KEY;
        }

        public NBTTagCompound serializeNBT() {
            NBTTagCompound n = new NBTTagCompound();
            n.setString("uuid", id);
            return n;
        }

        public void deserializeNBT(NBTTagCompound n) {
            id = n.getString("uuid");
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void data(ForgeTeamDataEvent event) {
            event.register(new Domain());
        }

        @SubscribeEvent
        public void loaded(ForgeTeamLoadedEvent event) {
            identity(event.getTeam());
        }

        @SubscribeEvent
        public void deleted(ForgeTeamDeletedEvent event) {
            ACTIVE.remove(identity(event.getTeam()));
        }
    }
}
