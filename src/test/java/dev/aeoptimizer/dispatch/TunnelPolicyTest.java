package dev.aeoptimizer.dispatch;

import static org.junit.Assert.*;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

public class TunnelPolicyTest {

    @Test
    public void fullSortedPassResumesAcrossSavesAndWaitsOnlyAtEnd() {
        TunnelPolicy p = new TunnelPolicy();
        p.setMode(TunnelPolicy.ROUND);
        assertTrue(p.visit(0, 4, 1));
        assertEquals(1, p.next(4));
        assertFalse(p.visit(0, 4, 1));
        NBTTagCompound n = new NBTTagCompound();
        p.write(n);
        TunnelPolicy copy = new TunnelPolicy();
        copy.read(n);
        assertEquals(1, copy.next(4));
        assertTrue(copy.visit(1, 4, 1));
        assertTrue(copy.visit(2, 4, 1));
        assertTrue(copy.visit(3, 4, 1));
        assertFalse(copy.visit(0, 4, 10));
        copy.write(n);
        p.read(n);
        assertFalse(p.visit(0, 4, 10));
        assertTrue(p.visit(0, 4, 11));
        p.setMode(TunnelPolicy.FIRST_AVAILABLE);
        p.setMode(TunnelPolicy.ROUND);
        assertEquals(0, p.next(4));
        assertTrue(p.visit(0, 4, 2));
    }

    @Test
    public void previewTierCursorsRestartOneGlobalPass() {
        NBTTagCompound n = new NBTTagCompound();
        n.setInteger("hnRouteMode", 2);
        n.setTag("hnRouteTiers", new net.minecraft.nbt.NBTTagList());
        n.setInteger("hnRouteNext", 3);
        n.setLong("hnRouteResume", 999);
        TunnelPolicy p = new TunnelPolicy();
        p.read(n);
        assertTrue(p.visit(0, 4, 1));
        p.write(n);
        assertFalse(n.hasKey("hnRouteTiers"));
        assertEquals(1, n.getInteger("hnRouteNext"));
    }

    @Test
    public void oldSavesMigrateDefaultPriorityWithoutLosingCursor() {
        NBTTagCompound n = new NBTTagCompound();
        n.setInteger("hnRouteMode", 2);
        n.setInteger("hnRouteNext", 2);
        n.setLong("hnRouteResume", 10);
        TunnelPolicy p = new TunnelPolicy();
        p.read(n);
        assertEquals(2, p.next(4));
        assertFalse(p.visit(2, 4, 5));
        assertTrue(p.visit(2, 4, 10));
    }
}
