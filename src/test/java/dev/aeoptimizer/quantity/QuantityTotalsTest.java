package dev.aeoptimizer.quantity;

import static org.junit.Assert.*;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

public class QuantityTotalsTest {

    @Test
    public void totalEachIgnoredEqualityAndDeletion() {
        QuantityTotals<String> q = new QuantityTotals<>();
        assertTrue(q.below(1, false, true));
        q.put("iron", 80, false);
        q.put("copper", 80, false);
        q.put("circuit", 500, true);
        assertFalse(q.below(100, false, true));
        assertTrue(q.below(100, true, true));
        assertFalse(q.below(100, true, false));
        q.put("iron", 100, false);
        assertFalse(q.below(100, true, true));
        q.put("iron", 0, false);
        assertTrue(q.below(100, true, true));
        q.put("copper", 0, false);
        assertTrue(q.below(1, false, true));
        assertFalse(q.below(0, false, true));
    }

    @Test
    public void duplicateNotificationsAndOverflowAreSafe() {
        QuantityTotals<String> q = new QuantityTotals<>();
        q.put("a", Long.MAX_VALUE, false);
        q.put("a", Long.MAX_VALUE, false);
        q.put("b", Long.MAX_VALUE, false);
        assertFalse(q.below(Long.MAX_VALUE, false, false));
        q.put("a", 0, false);
        assertFalse(q.below(Long.MAX_VALUE, false, false));
        q.put("b", Long.MAX_VALUE - 1, false);
        assertTrue(q.below(Long.MAX_VALUE, false, false));
    }

    @Test
    public void randomizedAbsoluteUpdatesMatchFullRecount() {
        QuantityTotals<Integer> q = new QuantityTotals<>();
        Map<Integer, Long> values = new HashMap<>();
        Random r = new Random(519);
        for (int i = 0; i < 10000; i++) {
            int key = r.nextInt(100);
            long amount = r.nextInt(1000);
            q.put(key, amount, key % 7 == 0);
            values.put(key, amount);
            long threshold = r.nextInt(2000) + 1;
            for (boolean ignore : new boolean[] { false, true }) {
                BigInteger sum = BigInteger.ZERO;
                long max = 0;
                for (Map.Entry<Integer, Long> e : values.entrySet()) if (!ignore || e.getKey() % 7 != 0) {
                    sum = sum.add(BigInteger.valueOf(e.getValue()));
                    max = Math.max(max, e.getValue());
                }
                assertEquals(sum.compareTo(BigInteger.valueOf(threshold)) < 0, q.below(threshold, false, ignore));
                assertEquals(max < threshold, q.below(threshold, true, ignore));
            }
        }
    }
}
