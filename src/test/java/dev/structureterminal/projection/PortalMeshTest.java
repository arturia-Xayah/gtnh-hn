package dev.structureterminal.projection;

import static org.junit.Assert.*;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.Test;

public class PortalMeshTest {

    @Test
    public void changedMachinesOnlyTouchLocalSectionsAndNeighbors() {
        int middle = SceneView.index(0, 0, 0);
        Map<Integer, Boolean> off = Collections.singletonMap(middle, false);
        Map<Integer, Boolean> on = Collections.singletonMap(middle, true);
        assertEquals(0, PortalMesh.machineChanges(off, off));
        assertEquals(1 << 13, PortalMesh.machineChanges(off, on));
        assertEquals(1 << 13, PortalMesh.machineChanges(off, Collections.emptyMap()));
        assertEquals(8, Integer.bitCount(PortalMesh.affected(SceneView.index(5, 5, 5))));
        assertEquals(1, PortalMesh.affected(0));
        assertEquals(1 << 26, PortalMesh.affected(35936));
    }

    @Test
    public void directQuadsKeepBoundaryLightAndDelegateComplexBlocks() {
        int[] cells = new int[SceneView.VOLUME];
        int center = SceneView.index(0, 0, 0);
        cells[center] = 1 << 8;
        boolean[] simple = { false, true };
        PortalMesh.Part part = PortalMesh.build(cells, simple, 1 << 13, true)[13];
        assertEquals(6, part.quads.length);
        cells[center + 1] = 13;
        part = PortalMesh.build(cells, simple, 1 << 13, false)[13];
        assertEquals(13, part.quads[5] >>> 19);
        part = PortalMesh.build(cells, simple, 1 << 13, true)[13];
        assertArrayEquals(new int[] { center }, part.fallback);
        cells[center + 1] = 2 << 8;
        part = PortalMesh.build(cells, simple, 1 << 13, false)[13];
        assertEquals(0, part.quads.length);
        assertArrayEquals(new int[] { center, center + 1 }, part.fallback);
    }

    @Test
    public void backSectionsAreCulledWithoutClippingTheExit() {
        PortalLens lens = PortalLens
            .plan(new double[] { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, -1, -1, 0, -2, 3.9, 4 }, 256, 256, 4, 4, 2048);
        for (int i = 0; i < 4; i++) {
            int shift = SceneView.fx(i) + 3 * SceneView.fz(i);
            assertTrue(PortalVisibility.visible(lens, 13, i, .5));
            assertTrue(PortalVisibility.visible(lens, 13 + shift, i, .5));
            assertFalse(PortalVisibility.visible(lens, 13 - shift, i, .5));
        }
    }

    @Test
    public void publicationRequiresEverySectionAndUsesOnlyTheOwnerThread() throws Exception {
        Thread owner = Thread.currentThread();
        AtomicLong time = new AtomicLong();
        StringBuilder trace = new StringBuilder();
        CountDownLatch prepared = new CountDownLatch(1);
        try (PortalBakes<Integer, Integer> queue = new PortalBakes<>(1, 1, time::get)) {
            PortalBakes<Integer, Integer>.Lane lane = queue.open((snapshot, mask) -> {
                assertNotSame(owner, Thread.currentThread());
                prepared.countDown();
                return mask;
            }, new PortalBakes.Output<Integer, Integer>() {

                public void stage(Integer snapshot, Integer mask, int section) {
                    assertSame(owner, Thread.currentThread());
                    assertEquals(5, mask.intValue());
                    trace.append(section);
                    time.addAndGet(2);
                }

                public void publish(Integer snapshot, int mask) {
                    assertSame(owner, Thread.currentThread());
                    trace.append("!");
                }

                public void fail(RuntimeException error) {
                    throw error;
                }
            });
            lane.offer(7, 5);
            assertTrue(prepared.await(3, TimeUnit.SECONDS));
            for (int i = 0; i < 1000 && trace.length() == 0; i++) {
                queue.pump(1);
                if (trace.length() == 0) Thread.sleep(1);
            }
            assertEquals("0", trace.toString());
            queue.pump(1);
            assertEquals("02!", trace.toString());
            lane.close();
        }
    }
}
