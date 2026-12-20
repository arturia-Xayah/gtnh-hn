package dev.aeoptimizer.dispatch;

import static org.junit.Assert.*;

import org.junit.Test;

public class DispatchPassTest {

    @Test
    public void twentyCraftsVisitCappedHighPriorityThenLowerPriority() {
        DispatchPass pass = new DispatchPass();
        assertEquals(20, pass.visit(0, 20));
        pass.accepted(5);
        assertEquals(1, pass.next());
        assertEquals(0, pass.visit(0, 15));
        assertEquals(15, pass.visit(1, 15));
        pass.accepted(15);
        assertEquals(0, pass.next());
        assertEquals(20, pass.visit(0, 20));
    }

    @Test
    public void busyOrRejectingPortsAreVisitedOnlyOnceInAPass() {
        DispatchPass pass = new DispatchPass();
        assertEquals(20, pass.visit(0, 20));
        assertEquals(20, pass.visit(1, 20));
        pass.accepted(4);
        assertEquals(2, pass.next());
        assertEquals(0, pass.visit(1, 16));
        assertEquals(16, pass.visit(2, 16));
    }

    @Test
    public void pausedBatchRetainsItsCursorAcrossNbtAndDoesNotLeakIntoANewBatch() {
        TunnelShare share = new TunnelShare();
        DispatchPass pass = new DispatchPass();
        share.passes.put("input|high|low", pass);
        pass.visit(0, 20);
        pass.accepted(5);
        net.minecraft.nbt.NBTTagCompound n = new net.minecraft.nbt.NBTTagCompound();
        share.write(n);
        TunnelShare loaded = new TunnelShare();
        loaded.read(n);
        pass = loaded.passes.get("input|high|low");
        assertEquals(1, pass.next());
        assertEquals(15, pass.visit(1, 15));
        pass.accepted(15);
        loaded.write(n);
        assertFalse(n.hasKey("hnFirstPasses"));
        loaded.clear();
        assertTrue(loaded.passes.isEmpty());
    }
}
