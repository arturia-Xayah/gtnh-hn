package dev.structureterminal.debug;

import static org.junit.Assert.*;

import java.math.BigInteger;
import java.util.Random;

import org.junit.Test;

public class PowerHistoryTest {

    @Test
    public void completedSecondsAreStableAndIncludeIdleTime() {
        PowerHistory h = new PowerHistory();
        h.touch(0);
        h.record(0, 128, 2);
        h.record(19, 512, 3);
        assertEquals(
            "0.00",
            h.window(19, 20)
                .current());
        PowerHistory.Window w = h.window(20, 20);
        assertEquals("0.25", w.current());
        assertEquals("358.40", w.voltage());
        assertEquals("89.60", w.power());
        h.record(20, 8192, 8);
        assertEquals(w.eu, h.window(39, 20).eu);
        assertEquals(
            "8192.00",
            h.window(40, 20)
                .voltage());
        assertEquals(
            "0.00",
            h.window(60, 20)
                .current());
    }

    @Test
    public void largePacketsNeverOverflowAndNoCapAcrossCalls() {
        PowerHistory h = new PowerHistory();
        h.record(10, Long.MAX_VALUE, Long.MAX_VALUE);
        h.record(10, Long.MAX_VALUE, Long.MAX_VALUE);
        BigInteger a = BigInteger.valueOf(Long.MAX_VALUE)
            .shiftLeft(1);
        assertEquals(a, h.window(20, 20).amps);
        assertEquals(a.multiply(BigInteger.valueOf(Long.MAX_VALUE)), h.totalEU());
        h.record(21, 0, 1);
        h.record(21, 1, -1);
        assertEquals(a, h.totalAmps());
    }

    @Test
    public void expiryResetAndClockRewind() {
        PowerHistory h = new PowerHistory();
        h.record(1, 32, 1);
        assertEquals(
            "32.00",
            h.window(1200, 1200)
                .voltage());
        assertEquals(
            "0.00",
            h.window(1220, 1200)
                .voltage());
        h.record(1220, 128, 2);
        assertEquals(
            "128.00",
            h.window(1240, 1200)
                .voltage());
        h.touch(0);
        assertEquals(BigInteger.ZERO, h.totalEU());
        h.record(0, 32, 1);
        h.clear(1);
        assertEquals(
            "0.00",
            h.window(20, 20)
                .current());
    }

    @Test
    public void everySecondWindowMatchesDenseBruteForceAcrossWraps() {
        PowerHistory h = new PowerHistory();
        h.touch(0);
        Random r = new Random(78);
        long[] a = new long[13000], e = new long[13000];
        for (int t = 0; t < a.length; t++) {
            for (int p = 0; p < 3; p++) {
                int amps = r.nextInt(10), v = 1 + r.nextInt(8192);
                h.record(t, v, amps);
                a[t] += amps;
                e[t] += v * amps;
            }
            for (int duration : new int[] { 20, 100, 1200, 6000 }) {
                PowerHistory.Window w = h.window(t, duration);
                long sumA = 0, sumE = 0;
                if (t % 20 != 0) continue;
                for (int j = (int) Math.max(0, w.endTick - duration); j < w.endTick; j++) {
                    sumA += a[j];
                    sumE += e[j];
                }
                assertEquals(BigInteger.valueOf(sumA), w.amps);
                assertEquals(BigInteger.valueOf(sumE), w.eu);
            }
        }
    }

    @Test
    public void partialInitialBucketAndLongIdleGap() {
        PowerHistory h = new PowerHistory();
        h.touch(7);
        h.record(7, 128, 2);
        h.record(19, 512, 3);
        PowerHistory.Window w = h.window(20, 6000);
        assertEquals(13, w.ticks);
        assertEquals(BigInteger.valueOf(5), w.amps);
        assertEquals(BigInteger.ZERO, h.window(1199, 72000).amps);
        assertEquals(BigInteger.valueOf(5), h.window(1200, 72000).amps);
        assertEquals(BigInteger.valueOf(5), h.window(1728000, 1728000).amps);
        assertEquals(BigInteger.ZERO, h.window(1729200, 1728000).amps);
    }

    @Test
    public void fullDayAndBucketWrapMatchSparseBruteForce() {
        PowerHistory h = new PowerHistory();
        h.touch(0);
        Random r = new Random(801);
        long[] times = new long[4000], currents = new long[4000], energy = new long[4000];
        for (int i = 0; i < times.length; i++) {
            long tick = i * 613L;
            times[i] = tick;
            long a = 1 + r.nextInt(20), v = 1 + r.nextInt(8192);
            currents[i] = a;
            energy[i] = a * v;
            h.record(tick, v, a);
            for (int duration : new int[] { 6000, 72000, 1728000 }) {
                PowerHistory.Window w = h.window(tick, duration);
                long start = Math.max(0, w.endTick - duration), amps = 0, eu = 0;
                for (int j = 0; j <= i; j++) if (times[j] >= start && times[j] < w.endTick) {
                    amps += currents[j];
                    eu += energy[j];
                }
                assertEquals(BigInteger.valueOf(amps), w.amps);
                assertEquals(BigInteger.valueOf(eu), w.eu);
            }
        }
    }
}
