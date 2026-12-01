package dev.aeoptimizer.quantity;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** Absolute quantities, never notification deltas. Two aggregates share the same identity map. */
public final class QuantityTotals<K> {

    private final Map<K, Entry> entries = new HashMap<>();
    private final Aggregate all = new Aggregate(), filtered = new Aggregate();

    private static final class Entry {

        final long amount;
        final boolean ignored;

        Entry(long amount, boolean ignored) {
            this.amount = amount;
            this.ignored = ignored;
        }
    }

    private static final class Aggregate {

        BigInteger sum = BigInteger.ZERO;
        final TreeMap<Long, Integer> amounts = new TreeMap<>();

        void add(long amount) {
            sum = sum.add(BigInteger.valueOf(amount));
            amounts.merge(amount, 1, Integer::sum);
        }

        void remove(long amount) {
            sum = sum.subtract(BigInteger.valueOf(amount));
            int n = amounts.get(amount);
            if (n == 1) amounts.remove(amount);
            else amounts.put(amount, n - 1);
        }

        boolean below(long threshold, boolean each) {
            return each ? amounts.isEmpty() || amounts.lastKey() < threshold
                : sum.compareTo(BigInteger.valueOf(threshold)) < 0;
        }
    }

    public void put(K key, long amount, boolean ignored) {
        Entry old = entries.get(key);
        if (old != null && old.amount == amount && old.ignored == ignored) return;
        if (old != null) {
            all.remove(old.amount);
            if (!old.ignored) filtered.remove(old.amount);
        }
        if (amount <= 0) entries.remove(key);
        else {
            entries.put(key, new Entry(amount, ignored));
            all.add(amount);
            if (!ignored) filtered.add(amount);
        }
    }

    public boolean below(long threshold, boolean each, boolean ignore) {
        return threshold >= 1 && (ignore ? filtered : all).below(threshold, each);
    }
}
