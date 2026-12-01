package dev.aeoptimizer.quantity;

import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.storage.IBaseMonitor;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IMEMonitorHandlerReceiver;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.me.cache.NetworkMonitor;
import appeng.me.storage.MEMonitorPassThrough;
import appeng.util.IterationCounter;

/** One live aggregate per target network/channel. No periodic full scan and no tick-old acceptance cache. */
@SuppressWarnings({ "rawtypes", "unchecked" })
public final class QuantityIndex {

    private static final WeakHashMap<NetworkMonitor<?>, QuantityIndex> INDICES = new WeakHashMap<>();
    private QuantityTotals<IAEStack<?>> totals = new QuantityTotals<>();
    private final Set<IAEStack<?>> dirty = new HashSet<>();
    private boolean rebuild = true, reading;
    private long revision, fullReads, keyReads;

    public static void clear() {
        INDICES.clear();
    }

    public static void changed(NetworkMonitor<?> net, IAEStack<?> key, Actionable mode) {
        if (mode != Actionable.MODULATE || key == null) return;
        QuantityIndex index = INDICES.get(net);
        if (index != null) index.changed(key);
    }

    public static void invalidate(NetworkMonitor<?> net) {
        QuantityIndex index = INDICES.get(net);
        if (index != null) index.invalidate();
    }

    private void invalidate() {
        revision++;
        rebuild = true;
        dirty.clear();
    }

    private void changed(IAEStack<?> key) {
        revision++;
        if (rebuild || dirty.contains(key)) return;
        // Cross-network point reads can enumerate the underlying network. Coalesce bursts rather
        // than repeat that traversal for every changed identity (without trusting notification deltas).
        if (dirty.size() >= 8) invalidate();
        else dirty.add(
            key.copy()
                .setStackSize(1));
    }

    private static boolean ignored(IAEStack<?> key) {
        return key instanceof IAEItemStack && AEApi.instance()
            .registries()
            .blockingModeIgnoreItem()
            .isIgnored(((IAEItemStack) key).getItemStack());
    }

    private static QuantityIndex watch(NetworkMonitor<?> net) {
        QuantityIndex existing = INDICES.get(net);
        if (existing != null) return existing;
        final QuantityIndex index = new QuantityIndex();
        INDICES.put(net, index);
        final java.lang.ref.WeakReference<QuantityIndex> owner = new java.lang.ref.WeakReference<>(index);
        net.addListener(new IMEMonitorHandlerReceiver() {

            public boolean isValid(Object token) {
                return owner.get() != null;
            }

            public void postChange(IBaseMonitor monitor, Iterable changes, BaseActionSource src) {
                QuantityIndex state = owner.get();
                if (state != null) for (Object key : changes) state.changed((IAEStack<?>) key);
            }

            public void onListUpdate() {
                QuantityIndex state = owner.get();
                if (state != null) state.invalidate();
            }
        }, null);
        return index;
    }

    public static boolean below(IMEMonitor<?> monitor, long threshold, boolean each, boolean ignore) {
        if (monitor == null) return true; // No inventory exposed for this channel, as in native blocking.
        IMEInventory inv = monitor;
        int depth = 0;
        while (inv instanceof MEMonitorPassThrough) {
            if (++depth > 32) return false;
            inv = ((MEMonitorPassThrough) inv).getInternal();
            if (inv == null) return false; // A disconnected proxy is not a proven empty network.
        }
        if (inv instanceof NetworkMonitor) {
            NetworkMonitor net = (NetworkMonitor) inv;
            QuantityIndex index = watch(net);
            return index.refresh(net) && index.totals.below(threshold, each, ignore);
        }
        // Local configured-interface inventories and unmonitored third-party storage cannot be cached safely.
        QuantityTotals<IAEStack<?>> snapshot = new QuantityTotals<>();
        for (Object value : inv.getAvailableItems(
            inv.getStackType()
                .createList(),
            IterationCounter.fetchNewId())) {
            IAEStack<?> key = (IAEStack<?>) value;
            if (key.getStackSize() > 0) snapshot.put(key, key.getStackSize(), ignored(key));
        }
        return snapshot.below(threshold, each, ignore);
    }

    private boolean refresh(NetworkMonitor net) {
        if (reading) return false;
        if (!rebuild && dirty.isEmpty()) return true;
        reading = true;
        long before = revision;
        try {
            if (rebuild) {
                fullReads++;
                QuantityTotals<IAEStack<?>> fresh = new QuantityTotals<>();
                for (Object value : net.getHandler()
                    .getAvailableItems(
                        net.getStackType()
                            .createList(),
                        IterationCounter.fetchNewId())) {
                    IAEStack<?> key = (IAEStack<?>) value;
                    if (key.getStackSize() > 0) fresh.put(
                        key.copy()
                            .setStackSize(1),
                        key.getStackSize(),
                        ignored(key));
                }
                totals = fresh;
            } else {
                for (IAEStack<?> key : dirty.toArray(new IAEStack<?>[0])) {
                    keyReads++;
                    IAEStack<?> current = net.getHandler()
                        .getAvailableItem(key, IterationCounter.fetchNewId());
                    totals.put(key, current == null ? 0 : Math.max(0, current.getStackSize()), ignored(key));
                }
            }
            if (before != revision) {
                invalidate();
                return false;
            }
            rebuild = false;
            dirty.clear();
            return true;
        } finally {
            reading = false;
        }
    }

    /** Diagnostic counters used by the headless regression fixture. */
    public static long[] reads(NetworkMonitor<?> net) {
        QuantityIndex index = INDICES.get(net);
        return index == null ? new long[2] : new long[] { index.fullReads, index.keyReads };
    }
}
