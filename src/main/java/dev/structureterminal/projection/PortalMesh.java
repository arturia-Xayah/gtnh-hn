package dev.structureterminal.projection;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CancellationException;

/** CPU-only, independent of the world, atlas, tile entities, Forge callbacks and GL. */
public final class PortalMesh {

    public static final int COUNT = 27;
    public static final int ALL = (1 << COUNT) - 1;
    private static final int[] DX = { 0, 0, 0, 0, -1, 1 };
    private static final int[] DY = { -1, 1, 0, 0, 0, 0 };
    private static final int[] DZ = { 0, 0, -1, 1, 0, 0 };

    private PortalMesh() {}

    public static int affected(int index) {
        int x = index % 33, z = index / 33 % 33, y = index / 1089, mask = 0;
        for (int sy = low(y); sy <= high(y); sy++) for (int sz = low(z); sz <= high(z); sz++)
            for (int sx = low(x); sx <= high(x); sx++) mask |= 1 << (sy * 9 + sz * 3 + sx);
        return mask;
    }

    private static int low(int c) {
        return Math.max(0, c - 1) / 11;
    }

    private static int high(int c) {
        return Math.min(32, c + 1) / 11;
    }

    public static int machineChanges(Map<Integer, ?> before, Map<Integer, ?> after) {
        int mask = 0;
        for (Integer i : before.keySet()) if (!after.containsKey(i)) mask |= affected(i);
        for (Map.Entry<Integer, ?> entry : after.entrySet()) {
            Integer i = entry.getKey();
            if (!before.containsKey(i) || !java.util.Objects.equals(before.get(i), entry.getValue()))
                mask |= affected(i);
        }
        return mask;
    }

    public static final class Part {

        // A face is an instance of the vanilla unit quad: adjacent light, 16-bit voxel index, side.
        public final int[] quads, fallback;

        private Part(int[] faces, int count, int[] other, int special) {
            quads = Arrays.copyOf(faces, count);
            fallback = Arrays.copyOf(other, special);
        }

        public boolean empty() {
            return quads.length == 0 && fallback.length == 0;
        }
    }

    public static Part[] build(int[] cells, boolean[] simple, int mask, boolean smooth) {
        Part[] parts = new Part[COUNT];
        int[] faces = new int[6 * 1331], other = new int[1331];
        for (int bits = mask & ALL; bits != 0; bits &= bits - 1) {
            if (Thread.currentThread()
                .isInterrupted()) throw new CancellationException();
            int part = Integer.numberOfTrailingZeros(bits);
            int x0 = part % 3 * 11, z0 = part / 3 % 3 * 11, y0 = part / 9 * 11;
            int count = 0, special = 0;
            for (int y = y0; y < y0 + 11; y++) for (int z = z0; z < z0 + 11; z++) for (int x = x0; x < x0 + 11; x++) {
                int i = (y * 33 + z) * 33 + x, id = cells[i] >>> 8;
                if (id == 0) continue;
                int start = count;
                boolean nativeBlock = id >= simple.length || !simple[id];
                for (int side = 0; side < 6; side++) {
                    int nx = x + DX[side], ny = y + DY[side], nz = z + DZ[side];
                    int neighbor = at(cells, nx, ny, nz), type = neighbor >>> 8;
                    if (type != 0 && type < simple.length && simple[type]) continue;
                    if (nativeBlock || type != 0 || (smooth && !uniform(cells, nx, ny, nz, side, neighbor & 15))) {
                        // Preserve mod and non-uniform AO semantics by delegating the entire block.
                        count = start;
                        other[special++] = i;
                        break;
                    }
                    faces[count++] = (neighbor & 15) << 19 | i << 3 | side;
                }
            }
            parts[part] = new Part(faces, count, other, special);
        }
        return parts;
    }

    private static int at(int[] cells, int x, int y, int z) {
        return x < 0 || x >= 33 || y < 0 || y >= 33 || z < 0 || z >= 33 ? 0 : cells[(y * 33 + z) * 33 + x];
    }

    private static boolean uniform(int[] cells, int x, int y, int z, int side, int light) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            int sample = at(
                cells,
                x + (side < 4 ? a : 0),
                y + (side < 2 ? 0 : b),
                z + (side < 2 ? b : side >= 4 ? a : 0));
            if ((sample >>> 8) != 0 || (sample & 15) != light) return false;
        }
        return true;
    }
}
