package dev.structureterminal.client.projection;

import org.lwjgl.opengl.GL11;

/** 33 cubed samples split into 3 x 3 x 3 display list pairs. Dirty borders include adjacent faces and AO. */
final class SceneSections {

    static final int SIDE = 11;
    private static final int COUNT = 27;
    private int base;
    private int dirty = (1 << COUNT) - 1;

    void dispose() {
        if (base != 0) GL11.glDeleteLists(base, COUNT * 2);
        base = 0;
    }

    void invalidate(int[] delta) {
        if (delta == null) {
            dirty = (1 << COUNT) - 1;
            return;
        }
        for (int i = 0; i < delta.length; i += 2) {
            int index = delta[i], x = index % 33, z = index / 33 % 33, y = index / 1089;
            for (int sy = low(y); sy <= high(y); sy++) for (int sz = low(z); sz <= high(z); sz++)
                for (int sx = low(x); sx <= high(x); sx++) dirty |= 1 << (sy * 9 + sz * 3 + sx);
        }
    }

    private static int low(int c) {
        return Math.max(0, c - 1) / SIDE;
    }

    private static int high(int c) {
        return Math.min(32, c + 1) / SIDE;
    }

    void compile(SceneTerrain terrain) {
        if (base == 0) {
            base = GL11.glGenLists(COUNT * 2);
            if (base == 0) throw new IllegalStateException("Portal display lists unavailable");
        }
        for (int bits = dirty; bits != 0; bits &= bits - 1) {
            int index = Integer.numberOfTrailingZeros(bits);
            for (int pass = 0; pass < 2; pass++) {
                GL11.glNewList(base + index + pass * COUNT, GL11.GL_COMPILE);
                try {
                    terrain.mesh(pass, index % 3 * SIDE, index / 9 * SIDE, index / 3 % 3 * SIDE, SIDE);
                } finally {
                    GL11.glEndList();
                }
            }
        }
        dirty = 0;
    }

    void draw(int pass) {
        for (int i = 0; i < COUNT; i++) GL11.glCallList(base + pass * COUNT + i);
    }
}
