package dev.structureterminal.projection;

/** A window in the entrance plane. Distances are in blocks from its centre, viewed from the eye side. */
public final class PortalLens {

    public final double eyeX, eyeY, distance, left, right, bottom, top;
    public final int width, height;
    public final boolean back;

    private PortalLens(double x, double y, double z, double l, double r, double b, double t, int w, int h) {
        back = z < 0;
        eyeX = back ? -x : x;
        eyeY = y;
        distance = Math.max(.02, Math.abs(z));
        left = back ? -r : l;
        right = back ? -l : r;
        bottom = b;
        top = t;
        width = w;
        height = h;
    }

    public static boolean use(boolean enabled, boolean snapshot, boolean failed) {
        return enabled && !snapshot && !failed;
    }

    public static double interpolate(double a, double b, double fraction, boolean angle) {
        double d = b - a;
        if (angle) d -= Math.floor((d + 180) / 360) * 360;
        return a + d * Math.max(0, Math.min(1, fraction));
    }

    public double[] frustum() {
        // Place the near plane just before the aperture. The exit plane clips the last epsilon.
        double near = distance * .999;
        double scale = near / distance;
        return new double[] { (left - eyeX) * scale, (right - eyeX) * scale, (bottom - eyeY) * scale,
            (top - eyeY) * scale, near, distance + SceneView.RANGE + 1 };
    }

    private static double det(double a, double b, double c, double d, double e, double f, double g, double h,
        double i) {
        return a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
    }

    /** Column-major clip-from-gate matrix, with (0,0,0) at the bottom centre. */
    public static PortalLens plan(double[] m, int vw, int vh, int gw, int gh, int cap) {
        return plan(m, vw, vh, gw, gh, cap, SceneQuality.AUTO);
    }

    public static PortalLens plan(double[] m, int vw, int vh, int gw, int gh, int cap, SceneQuality quality) {
        if (m == null || m.length != 16 || vw <= 0 || vh <= 0 || gw <= 0 || gh <= 0 || cap < 1) return null;
        for (double value : m) if (!Double.isFinite(value)) return null;
        // At the projective eye clip X, Y and W vanish, even for camera bob, FOV changes or third person.
        double d = det(m[0], m[4], m[8], m[1], m[5], m[9], m[3], m[7], m[11]);
        if (Math.abs(d) < 1e-10) return null;
        double x = -det(m[12], m[4], m[8], m[13], m[5], m[9], m[15], m[7], m[11]) / d;
        double y = -det(m[0], m[12], m[8], m[1], m[13], m[9], m[3], m[15], m[11]) / d;
        double z = -det(m[0], m[4], m[12], m[1], m[5], m[13], m[3], m[7], m[15]) / d;

        // Clip the rectangle in its own coordinates BEFORE perspective division.
        // Each of the six half-planes can introduce at most one additional vertex.
        double[] points = new double[24], scratch = new double[24];
        points[0] = points[6] = -.5 * gw;
        points[2] = points[4] = .5 * gw;
        points[5] = points[7] = gh;
        int n = 8;
        for (int p = 0; p < 6; p++) {
            int row = p / 2, sign = (p & 1) == 0 ? 1 : -1;
            double a = m[3] + sign * m[row], b = m[7] + sign * m[row + 4], c = m[15] + sign * m[row + 12];
            int count = 0;
            double u = points[n - 2], v = points[n - 1], old = a * u + b * v + c;
            for (int j = 0; j < n; j += 2) {
                double s = points[j], t = points[j + 1], now = a * s + b * t + c;
                if ((old < 0) != (now < 0)) {
                    double f = old / (old - now);
                    scratch[count++] = u + f * (s - u);
                    scratch[count++] = v + f * (t - v);
                }
                if (now >= 0) {
                    scratch[count++] = s;
                    scratch[count++] = t;
                }
                u = s;
                v = t;
                old = now;
            }
            if (count < 6) return null;
            n = count;
            double[] swap = points;
            points = scratch;
            scratch = swap;
        }
        double l = gw, r = -gw, b = gh, t = 0, x0 = 1, x1 = -1, y0 = 1, y1 = -1;
        for (int j = 0; j < n; j += 2) {
            double u = points[j], v = points[j + 1], w = m[3] * u + m[7] * v + m[15];
            if (w <= 1e-8) return null;
            double sx = (m[0] * u + m[4] * v + m[12]) / w, sy = (m[1] * u + m[5] * v + m[13]) / w;
            x0 = Math.min(x0, sx);
            x1 = Math.max(x1, sx);
            y0 = Math.min(y0, sy);
            y1 = Math.max(y1, sy);
            l = Math.min(l, u);
            r = Math.max(r, u);
            b = Math.min(b, v);
            t = Math.max(t, v);
        }
        if (r - l < 1e-7 || t - b < 1e-7 || x1 <= x0 || y1 <= y0) return null;
        double pixelsX = (x1 - x0) * vw * .5, pixelsY = (y1 - y0) * vh * .5;
        if (quality.fps > 0) {
            // A held frame must cover newly exposed edges during camera motion, without stretching a cropped image.
            pixelsX *= gw / (r - l);
            pixelsY *= gh / (t - b);
            l = -gw * .5;
            r = gw * .5;
            b = 0;
            t = gh;
        }
        if (quality.edge > 0) {
            cap = Math.min(cap, quality.edge);
            double scale = cap / Math.max(pixelsX, pixelsY);
            pixelsX *= scale;
            pixelsY *= scale;
        }
        int width = bucket(pixelsX, cap), height = bucket(pixelsY, cap);
        return new PortalLens(x, y - gh * .5, z, l, r, b - gh * .5, t - gh * .5, width, height);
    }

    private static int bucket(double pixels, int cap) {
        return Math.min(cap, Math.max(64, (int) Math.ceil(Math.min(pixels, cap) / 64) * 64));
    }
}
