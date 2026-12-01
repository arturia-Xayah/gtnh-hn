package dev.structureterminal.compat;

import static org.junit.Assert.*;

import java.util.HashSet;
import java.util.Map;

import org.junit.Test;

public class NamespaceIdsTest {

    @Test
    public void exactBijectionAndStableExternalKeys() {
        assertEquals(18, NamespaceIds.LEGACY.size());
        assertEquals(18, new HashSet<>(NamespaceIds.LEGACY.values()).size());
        for (Map.Entry<String, String> e : NamespaceIds.LEGACY.entrySet()) {
            assertEquals(e.getValue(), NamespaceIds.current(e.getKey()));
            assertEquals(e.getKey(), NamespaceIds.storage(e.getValue()));
            assertEquals(e.getKey(), NamespaceIds.storage(e.getKey()));
            assertEquals(e.getValue(), NamespaceIds.current(e.getValue()));
        }
    }

    @Test
    public void foreignAndUnknownNamesAreNeverRewritten() {
        for (String s : new String[] { "gregtech:gt.blockmachines", "aestoragevault:casing",
            "structureterminal:unknown", "arbitrary structureterminal:core text", "aeorderoptimizer:controller" }) {
            assertEquals(s, NamespaceIds.current(s));
            assertEquals(s, NamespaceIds.storage(s));
        }
    }
}
