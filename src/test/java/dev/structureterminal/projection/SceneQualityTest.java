package dev.structureterminal.projection;

import static org.junit.Assert.*;

import org.junit.Test;

public class SceneQualityTest {

    @Test
    public void buttonsCycleIndependentlyAndUnknownValuesUseAuto() {
        SceneQuality q = SceneQuality.AUTO.nextEdge(true)
            .nextFps(true);
        assertEquals(2048, q.edge);
        assertEquals(144, q.fps);
        assertEquals(0, q.nextFps(false).fps);
        assertEquals(2048, q.nextFps(false).edge);
        assertEquals(0, q.nextEdge(false).edge);
        assertEquals(144, q.nextEdge(false).fps);
        assertEquals(0, new SceneQuality(-1, 512).fps);
        assertEquals(0, new SceneQuality(30, Integer.MAX_VALUE).edge);
        assertEquals(0, SceneQuality.AUTO.edge);
    }

    @Test
    public void frameDeadlinesAreLocalAndDoNotDrift() {
        SceneQuality.Clock clock = new SceneQuality.Clock();
        SceneQuality.Clock other = new SceneQuality.Clock();
        int draws = 0;
        for (int i = 0; i < 1440; i++) {
            long time = i * 1_000_000_000L / 144;
            if (clock.redraw(i, time, false, 45)) draws++;
            assertFalse(clock.redraw(i, time, false, 45));
            assertTrue(other.redraw(i, time, false, 0));
        }
        assertEquals(450, draws);
    }

    @Test
    public void crossingThePlaneAndResumingAfterPauseAreImmediate() {
        SceneQuality.Clock clock = new SceneQuality.Clock();
        assertTrue(clock.redraw(1, 0, false, 10));
        assertFalse(clock.redraw(2, 1, false, 10));
        assertTrue(clock.redraw(3, 2, true, 10));
        assertTrue(clock.redraw(4, 12_000_000_000L, true, 10));
        assertFalse(clock.redraw(5, 12_001_000_000L, true, 10));
        assertTrue(clock.redraw(6, 12_002_000_000L, true, 60));
    }

    @Test
    public void cappedImagesCoverTheWholeGateAndRespectLocalCeiling() {
        double[] m = { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, -1, -1, -.5, -2, .9, 1 };
        PortalLens auto = PortalLens.plan(m, 640, 480, 4, 4, 2048, SceneQuality.AUTO);
        assertEquals(-.5, auto.left, 1e-9);
        assertEquals(640, auto.width);
        PortalLens held = PortalLens.plan(m, 640, 480, 4, 4, 768, new SceneQuality(30, 1536));
        assertEquals(-2, held.left, 1e-9);
        assertEquals(2, held.right, 1e-9);
        assertEquals(768, Math.max(held.width, held.height));
        PortalLens fixed = PortalLens.plan(m, 640, 480, 4, 4, 2048, new SceneQuality(0, 512));
        assertEquals(auto.left, fixed.left, 1e-9);
        assertEquals(512, Math.max(fixed.width, fixed.height));
    }
}
