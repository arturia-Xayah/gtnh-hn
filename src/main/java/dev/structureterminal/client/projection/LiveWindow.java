package dev.structureterminal.client.projection;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import dev.structureterminal.TerminalConfig;
import dev.structureterminal.projection.PortalLens;
import dev.structureterminal.projection.Projection;
import dev.structureterminal.projection.SceneQuality;

/** Client render thread only. The mask lives in the private scene depth attachment, never the world's stencil. */
final class LiveWindow {

    private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer model = BufferUtils.createFloatBuffer(16);
    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private final double[] clip = new double[16];
    private int textureLimit;

    PortalLens read(Projection gate, SceneQuality quality) {
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, model);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        if (textureLimit == 0) textureLimit = GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
        for (int column = 0; column < 16; column += 4) for (int row = 0; row < 4; row++) {
            double value = 0;
            for (int k = 0; k < 4; k++) value += (double) projection.get(k * 4 + row) * model.get(column + k);
            clip[column + row] = value;
        }
        return PortalLens.plan(
            clip,
            viewport.get(2),
            viewport.get(3),
            gate.width,
            gate.height,
            Math.min(textureLimit, TerminalConfig.portalPixelLimit),
            quality);
    }

    static int reuse(int allocated, int wanted) {
        // Retain one bucket of slack while walking back and forth across a resize boundary.
        return allocated >= wanted && allocated - wanted <= 64 ? allocated : wanted;
    }

    static void setup(PortalLens lens, Projection gate, Projection.Path path, int exit) {
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CLIP_PLANE0);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glDepthRange(0, 1);
        // Outside the aperture depth is already zero. Rasterize only its interior to far depth.
        GL11.glColorMask(false, false, false, false);
        GL11.glDepthFunc(GL11.GL_ALWAYS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(lens.left, lens.right, lens.bottom, lens.top, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glTranslated(0, -gate.height * .5, -1);
        if (lens.back) GL11.glScaled(-1, 1, 1);
        SceneOptics.aperture(gate, path, lens.back);
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        double[] f = lens.frustum();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glFrustum(f[0], f[1], f[2], f[3], f[4], f[5]);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glTranslated(-lens.eyeX, -lens.eyeY, -lens.distance);
        GL11.glRotated(180 + 90 * (exit & 3), 0, 1, 0);
    }

    static void composite(PortalLens lens, Projection gate, Projection.Path path, int transparency) {
        int matrix = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            // Reproject the cropped portion into exactly the same physical aperture as the final depth seal.
            GL11.glLoadIdentity();
            GL11.glScaled(1 / (lens.right - lens.left), 1 / (lens.top - lens.bottom), 1);
            GL11.glTranslated(-gate.width * .5 - lens.left, -gate.height * .5 - lens.bottom, 0);
            GL11.glScaled(gate.width, gate.height, 1);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            SceneOptics.drawDestination(gate, path, lens.back, transparency);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(matrix);
        }
    }
}
