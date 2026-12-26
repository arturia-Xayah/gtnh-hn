package dev.structureterminal.projection;

import java.util.Arrays;

/** Optional single-revision terrain patches. Never patch shared arrays in place. */
public final class TerrainDelta {

    private static final int LIMIT = 2048;

    private TerrainDelta() {}

    public static int[] encode(int[] base, int[] next) {
        if (base == null || next == null || base.length != SceneView.VOLUME || base.length != next.length) return null;
        int[] delta = new int[32];
        int size = 0;
        for (int i = 0; i < next.length; i++) {
            if (base[i] == next[i]) continue;
            if (size >= LIMIT * 2) return null;
            if (size == delta.length) delta = Arrays.copyOf(delta, size * 2);
            delta[size++] = i;
            delta[size++] = next[i];
        }
        return Arrays.copyOf(delta, size);
    }

    public static int[] apply(int[] base, long revision, long expectedBase, int[] delta) {
        if (base == null || base.length != SceneView.VOLUME
            || revision != expectedBase
            || delta == null
            || delta.length > LIMIT * 2
            || (delta.length & 1) != 0) return null;
        int[] result = base.clone();
        int last = -1;
        for (int i = 0; i < delta.length; i += 2) {
            int index = delta[i];
            if (index <= last || index >= result.length) return null;
            result[index] = delta[i + 1];
            last = index;
        }
        return result;
    }
}
