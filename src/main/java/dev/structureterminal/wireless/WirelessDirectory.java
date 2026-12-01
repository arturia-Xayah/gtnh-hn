package dev.structureterminal.wireless;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** Server-thread directory. Offline inputs keep their reservation; unload order cannot change the winner. */
public final class WirelessDirectory extends WorldSavedData {

    public static final int MAX_CHANNELS = 256;
    private static final String KEY = "hn_wireless_eu";
    private final Map<String, Channel> channels = new LinkedHashMap<>();
    private final Map<String, Map<String, Channel>> domains = new HashMap<>();
    private long sequence;

    public WirelessDirectory(String name) {
        super(name);
    }

    public static WirelessDirectory get() {
        World world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        WirelessDirectory data = (WirelessDirectory) world.perWorldStorage.loadData(WirelessDirectory.class, KEY);
        if (data == null) {
            data = new WirelessDirectory(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    public static boolean validName(String name) {
        if (name == null || name.isEmpty() || name.codePointCount(0, name.length()) > 32) return false;
        return name.codePoints()
            .allMatch(
                c -> c == '_' || c >= 'a' && c <= 'z'
                    || c >= 'A' && c <= 'Z'
                    || c >= '0' && c <= '9'
                    || Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN);
    }

    public static final class Endpoint {

        public final String id;
        public final int dim, x, y, z;
        public boolean input;
        public String worldName = "";
        public long order;
        public final WirelessTraffic traffic = new WirelessTraffic();

        Endpoint(WirelessTile tile, long order) {
            this(
                tile.endpoint,
                tile.getWorldObj().provider.dimensionId,
                tile.xCoord,
                tile.yCoord,
                tile.zCoord,
                tile.input,
                order);
            worldName = tile.getWorldObj().provider.getDimensionName();
        }

        Endpoint(String id, int dim, int x, int y, int z, boolean input, long order) {
            this.id = id;
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
            this.input = input;
            this.order = order;
        }

        boolean at(WirelessTile tile) {
            return dim == tile.getWorldObj().provider.dimensionId && x == tile.xCoord
                && y == tile.yCoord
                && z == tile.zCoord;
        }
    }

    public static final class Channel {

        public final String id, domain;
        public String name;
        public final Map<String, Endpoint> endpoints = new LinkedHashMap<>();
        final Map<String, WirelessTile> live = new LinkedHashMap<>();
        private List<WirelessTile> outputs = Collections.emptyList();
        private List<Endpoint> endpointList = Collections.emptyList();
        private int inputs;
        public String winner = "";

        Channel(String id, String domain, String name) {
            this.id = id;
            this.domain = domain;
            this.name = name;
        }

        void rebuild() {
            winner = "";
            inputs = 0;
            endpointList = Collections.unmodifiableList(new ArrayList<>(endpoints.values()));
            long first = Long.MAX_VALUE;
            for (Endpoint e : endpoints.values()) if (e.input) {
                inputs++;
                if (e.order < first) {
                    first = e.order;
                    winner = e.id;
                }
            }
            List<WirelessTile> out = new ArrayList<>();
            for (Endpoint e : endpoints.values()) {
                WirelessTile t = live.get(e.id);
                if (!e.input && t != null) out.add(t);
            }
            outputs = Collections.unmodifiableList(out);
        }

        public List<WirelessTile> outputs() {
            return outputs;
        }

        public List<Endpoint> endpoints() {
            return endpointList;
        }

        public int inputCount() {
            return inputs;
        }

        public int outputCount() {
            return endpoints.size() - inputCount();
        }
    }

    public Channel channel(String id) {
        return channels.get(id);
    }

    public List<Channel> list(String domain) {
        List<Channel> list = new ArrayList<>(
            domains.getOrDefault(domain, Collections.emptyMap())
                .values());
        list.sort((a, b) -> a.name.compareTo(b.name));
        return list;
    }

    public Channel create(String domain, String name) {
        if (!validName(name) || domain.isEmpty()) throw new IllegalArgumentException("name");
        Map<String, Channel> named = domains.computeIfAbsent(domain, k -> new HashMap<>());
        if (named.containsKey(name)) throw new IllegalArgumentException("duplicate");
        if (named.size() >= MAX_CHANNELS) throw new IllegalArgumentException("limit");
        Channel c = new Channel(
            UUID.randomUUID()
                .toString(),
            domain,
            name);
        channels.put(c.id, c);
        named.put(name, c);
        markDirty();
        return c;
    }

    public void rename(Channel c, String name) {
        if (!validName(name)) throw new IllegalArgumentException("name");
        Map<String, Channel> named = domains.get(c.domain);
        Channel existing = named.get(name);
        if (existing != null && existing != c) throw new IllegalArgumentException("duplicate");
        named.remove(c.name);
        c.name = name;
        named.put(name, c);
        markDirty();
    }

    public void delete(Channel c) {
        channels.remove(c.id);
        domains.get(c.domain)
            .remove(c.name);
        c.live.clear();
        c.outputs = Collections.emptyList();
        c.winner = "";
        markDirty();
    }

    public boolean attach(WirelessTile tile) {
        Channel c = channel(tile.channel);
        if (c == null || !c.domain.equals(tile.domain)) return false;
        Endpoint old = c.endpoints.get(tile.endpoint);
        if (old != null && !old.at(tile)) return false; // Copied tile data must not impersonate the original endpoint.
        if (old == null) {
            c.endpoints.put(tile.endpoint, new Endpoint(tile, ++sequence));
            markDirty();
        } else if (old.input != tile.input) {
            old.input = tile.input;
            old.order = ++sequence;
            markDirty();
        }
        c.endpoints.get(tile.endpoint).worldName = tile.getWorldObj().provider.getDimensionName();
        c.live.put(tile.endpoint, tile);
        c.rebuild();
        return true;
    }

    public void detach(WirelessTile tile, boolean leave) {
        Channel c = channel(tile.channel);
        if (c == null) return;
        Endpoint e = c.endpoints.get(tile.endpoint);
        if (e == null || !e.at(tile)) return;
        if (c.live.get(tile.endpoint) == tile) c.live.remove(tile.endpoint);
        if (leave) {
            c.endpoints.remove(tile.endpoint);
            markDirty();
        }
        c.rebuild();
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        channels.clear();
        domains.clear();
        sequence = n.getLong("sequence");
        NBTTagList list = n.getTagList("channels", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            Channel c = new Channel(tag.getString("id"), tag.getString("domain"), tag.getString("name"));
            NBTTagList ends = tag.getTagList("ends", 10);
            for (int j = 0; j < ends.tagCount(); j++) {
                NBTTagCompound e = ends.getCompoundTagAt(j);
                Endpoint p = new Endpoint(
                    e.getString("id"),
                    e.getInteger("dim"),
                    e.getInteger("x"),
                    e.getInteger("y"),
                    e.getInteger("z"),
                    e.getBoolean("input"),
                    e.getLong("order"));
                p.worldName = e.getString("worldName");
                sequence = Math.max(sequence, p.order);
                c.endpoints.put(p.id, p);
            }
            c.rebuild();
            channels.put(c.id, c);
            domains.computeIfAbsent(c.domain, k -> new HashMap<>())
                .put(c.name, c);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        n.setLong("sequence", sequence);
        NBTTagList list = new NBTTagList();
        for (Channel c : channels.values()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("id", c.id);
            tag.setString("domain", c.domain);
            tag.setString("name", c.name);
            NBTTagList ends = new NBTTagList();
            for (Endpoint e : c.endpoints.values()) {
                NBTTagCompound t = new NBTTagCompound();
                t.setString("id", e.id);
                t.setInteger("dim", e.dim);
                t.setInteger("x", e.x);
                t.setInteger("y", e.y);
                t.setInteger("z", e.z);
                t.setString("worldName", e.worldName);
                t.setBoolean("input", e.input);
                t.setLong("order", e.order);
                ends.appendTag(t);
            }
            tag.setTag("ends", ends);
            list.appendTag(tag);
        }
        n.setTag("channels", list);
    }
}
