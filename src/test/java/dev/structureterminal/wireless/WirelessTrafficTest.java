package dev.structureterminal.wireless;

import static org.junit.Assert.*;

import org.junit.Test;

public class WirelessTrafficTest {

    @Test
    public void rollingWindowsExpireAcrossIdleAndWrapWithoutTickWork() {
        WirelessTraffic stats = new WirelessTraffic();
        stats.record(36000, 128, 2);
        stats.record(36000, 512, 3);
        assertArrayEquals(new double[] { 1792, 5 }, stats.window(36004, 5), 0);
        assertArrayEquals(new double[] { 0, 0 }, stats.window(36005, 5), 0);
        assertEquals(1792, stats.window(36059, 60)[0], 0);
        assertEquals(0, stats.window(36060, 60)[0], 0);
        assertEquals(1792, stats.window(39599, 3600)[0], 0);
        assertEquals(0, stats.window(39660, 3600)[0], 0);
        assertEquals(1792, stats.window(122399, 86400)[0], 0);
        assertEquals(0, stats.window(126000, 86400)[0], 0);
        stats.record(200000, 32, 1);
        assertArrayEquals(new double[] { 32, 1 }, stats.window(200000, 5), 0);
    }

    @Test
    public void largePacketsDoNotOverflowAndRejectedTransfersDoNotCount() {
        WirelessTraffic stats = new WirelessTraffic();
        stats.record(10, Long.MAX_VALUE, Long.MAX_VALUE);
        stats.record(10, Long.MAX_VALUE, 0);
        assertTrue(Double.isFinite(stats.window(10, 5)[0]));
        assertEquals((double) Long.MAX_VALUE * Long.MAX_VALUE, stats.window(10, 5)[0], 0);
        assertEquals((double) Long.MAX_VALUE, stats.window(10, 5)[1], 0);
    }

    @Test
    public void hotPathPerformanceSample() {
        WirelessTraffic stats = new WirelessTraffic();
        long start = System.nanoTime();
        for (int i = 0; i < 2000000; i++) stats.record(i / 10000, 8192, 32);
        long elapsed = System.nanoTime() - start;
        assertEquals(10000.0 * 32 * 5, stats.window(199, 5)[1], 0);
        System.out
            .println("WIRELESS_TRAFFIC 2000000 records ns=" + elapsed + " ns_per_record=" + (elapsed / 2000000.0));
    }
}
