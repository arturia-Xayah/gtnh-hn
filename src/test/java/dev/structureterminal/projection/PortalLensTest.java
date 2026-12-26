package dev.structureterminal.projection;

import static org.junit.Assert.*;

import java.util.Arrays;

import org.junit.Test;

public class PortalLensTest {

    // Symmetric 90-degree perspective, eye height 2, plane at depth d.
    private PortalLens lens(double x, double d, int cap) {
        return PortalLens
            .plan(new double[] { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, -1, -1, -x, -2, d - .1, d }, 1024, 1024, 4, 4, cap);
    }

    @Test
    public void flagsPreserveLegacyAndSnapshot() {
        assertFalse(PortalLens.use(false, false, false));
        assertFalse(PortalLens.use(true, true, false));
        assertFalse(PortalLens.use(true, false, true));
        assertTrue(PortalLens.use(true, false, false));
    }

    @Test
    public void cropAndOffAxisFrustumMapPortalCorners() {
        PortalLens a = lens(1, 4, 2048);
        assertEquals(512, a.width);
        assertEquals(1, a.eyeX, 1e-9);
        double[] f = a.frustum();
        assertEquals(-3, f[0] * a.distance / f[4], 1e-9);
        assertEquals(1, f[1] * a.distance / f[4], 1e-9);
        assertEquals(256, lens(0, 8, 2048).width);
        assertEquals(512, lens(0, 1, 512).width);
        assertEquals(-1, lens(0, 1, 2048).left, 1e-9);
        assertNull(lens(9, 4, 2048));
        assertNull(lens(0, -4, 2048));
    }

    @Test
    public void actorsWrapWithoutExtrapolation() {
        assertEquals(180, PortalLens.interpolate(179, -179, .5, true), 1e-9);
        assertEquals(6, PortalLens.interpolate(4, 8, .5, false), 1e-9);
        assertEquals(8, PortalLens.interpolate(4, 8, 2, false), 1e-9);
    }

    @Test
    public void deltaRequiresExactBaselineAndCanonicalPairs() {
        int[] a = new int[SceneView.VOLUME], b = a.clone();
        b[0] = 2;
        b[35936] = 54;
        int[] patch = TerrainDelta.encode(a, b);
        assertArrayEquals(new int[] { 0, 2, 35936, 54 }, patch);
        assertArrayEquals(b, TerrainDelta.apply(a, 1, 1, patch));
        assertEquals(0, a[0]);
        assertNull(TerrainDelta.apply(a, 2, 1, patch));
        assertNull(TerrainDelta.apply(a, 1, 1, new int[] { 0, 2, 0, 4 }));
        assertNull(TerrainDelta.apply(a, 1, 1, new int[] { -1, 22 }));
        Arrays.fill(b, 3);
        assertNull(TerrainDelta.encode(a, b));
    }
}
