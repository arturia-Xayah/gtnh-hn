package dev.structureterminal.compat;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Exact legacy identities only: never reinterpret arbitrary NBT strings or unrelated mods. */
public final class NamespaceIds {

    public static final String ID = "gtnh-hn";
    public static final Map<String, String> LEGACY;
    private static final Map<String, String> STORAGE;
    static {
        Map<String, String> names = new LinkedHashMap<>();
        add(
            names,
            "structureterminal",
            "structure_terminal",
            "portal_projector",
            "wireless_cable",
            "power_debug",
            "me_packing_tape",
            "package",
            "me_transfer",
            "integrated_pattern");
        add(
            names,
            "aeorderoptimizer",
            "core",
            "high_core_unit",
            "batch_dispatch_limit_card",
            "dual_storage_bus",
            "kind_limit_card",
            "subnet_quantity_limit_card");
        add(names, "aestoragevault", "controller", "access", "output", "resonance_casing");
        LEGACY = Collections.unmodifiableMap(names);
        Map<String, String> reverse = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : names.entrySet()) {
            if (reverse.put(e.getValue(), e.getKey()) != null)
                throw new IllegalStateException("Ambiguous namespace migration");
        }
        STORAGE = Collections.unmodifiableMap(reverse);
    }

    private NamespaceIds() {}

    private static void add(Map<String, String> names, String domain, String... paths) {
        for (String path : paths) names.put(domain + ":" + path, ID + ":" + path);
    }

    public static String current(String name) {
        return LEGACY.getOrDefault(name, name);
    }

    /** External vault keys must not change when the item registry name changes. */
    public static String storage(String name) {
        return STORAGE.getOrDefault(name, name);
    }
}
