package dev.aeoptimizer.planning;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.WeakHashMap;

/** Coalesce identical diagnostics while one player's same request screen is being recalculated. */
public final class ReportGate {

    private final Map<Object, Session> sessions = new WeakHashMap<>();

    private static final class Session {

        final java.lang.ref.WeakReference<Object> screen, grid;
        final String request;
        final LinkedHashSet<String> seen = new LinkedHashSet<>();

        Session(Object screen, Object grid, String request) {
            this.screen = new java.lang.ref.WeakReference<>(screen);
            this.grid = new java.lang.ref.WeakReference<>(grid);
            this.request = request;
        }
    }

    public synchronized boolean first(Object player, Object screen, Object grid, String request, String diagnostic) {
        Session s = sessions.get(player);
        if (s == null || s.screen.get() != screen || s.grid.get() != grid || !s.request.equals(request)) {
            s = new Session(screen, grid, request);
            sessions.put(player, s);
        }
        if (!s.seen.add(diagnostic)) return false;
        // Bounded even for pathological large graphs; retain the newest 1024 reports.
        if (s.seen.size() > 1024) s.seen.remove(
            s.seen.iterator()
                .next());
        return true;
    }

    public synchronized void clear() {
        sessions.clear();
    }
}
