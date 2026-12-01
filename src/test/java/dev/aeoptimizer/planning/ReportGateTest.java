package dev.aeoptimizer.planning;

import static org.junit.Assert.*;

import org.junit.Test;

public class ReportGateTest {

    @Test
    public void duplicatePreviewCoalescesButChangedRequestAndOtherPlayersDoNot() {
        ReportGate gate = new ReportGate();
        Object player = new Object(), screen = new Object(), grid = new Object();
        assertTrue(gate.first(player, screen, grid, "helmet:1", "iron+gold"));
        assertFalse(gate.first(player, screen, grid, "helmet:1", "iron+gold"));
        assertTrue(gate.first(player, screen, grid, "helmet:1", "iron+gold+copper"));
        assertTrue(gate.first(player, screen, grid, "helmet:2", "iron+gold"));
        assertTrue(gate.first(player, new Object(), grid, "helmet:2", "iron+gold"));
        assertTrue(gate.first(new Object(), screen, grid, "helmet:1", "iron+gold"));
        gate.clear();
        assertTrue(gate.first(player, screen, grid, "helmet:1", "iron+gold"));
    }
}
