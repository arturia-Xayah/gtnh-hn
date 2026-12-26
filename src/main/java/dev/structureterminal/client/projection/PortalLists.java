package dev.structureterminal.client.projection;

import java.util.function.IntConsumer;

import org.lwjgl.opengl.GL11;

import dev.structureterminal.projection.PortalLens;
import dev.structureterminal.projection.PortalMesh;
import dev.structureterminal.projection.PortalVisibility;

/** Two banks of paired display lists. Commit swaps just the selected sections, both passes together. */
final class PortalLists {

    private static final int N = PortalMesh.COUNT;
    private int base, front, present, staged;
    private boolean ready;

    boolean ready() {
        return ready;
    }

    void stage(int section, boolean empty, IntConsumer compile) {
        int bit = 1 << section;
        if (empty) {
            staged &= ~bit;
            return;
        }
        if (base == 0) {
            base = GL11.glGenLists(4 * N);
            if (base == 0) throw new IllegalStateException("No portal display lists");
        }
        int target = base + section + ((front & bit) == 0 ? 2 * N : 0);
        for (int pass = 0; pass < 2; pass++) {
            GL11.glNewList(target + pass * N, GL11.GL_COMPILE);
            try {
                compile.accept(pass);
            } finally {
                GL11.glEndList();
            }
        }
        staged |= bit;
    }

    void publish(int mask) {
        present = (present & ~mask) | (staged & mask);
        front ^= mask;
        staged = 0;
        ready = true;
    }

    void draw(int pass, PortalLens lens, int facing, double cy) {
        for (int bits = present; bits != 0; bits &= bits - 1) {
            int i = Integer.numberOfTrailingZeros(bits);
            if (PortalVisibility.visible(lens, i, facing, cy))
                GL11.glCallList(base + i + N * pass + ((front & (1 << i)) == 0 ? 0 : N * 2));
        }
    }

    void dispose() {
        if (base != 0) GL11.glDeleteLists(base, 4 * N);
        base = front = present = staged = 0;
        ready = false;
    }
}
