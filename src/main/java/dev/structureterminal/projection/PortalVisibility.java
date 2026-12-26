package dev.structureterminal.projection;

/** Conservative section/frustum intersection in exit-local coordinates. No near-plane division. */
public final class PortalVisibility {

    private PortalVisibility() {}

    public static boolean visible(PortalLens lens, int section, int exit, double cy) {
        double x = (section % 3 - 1) * 11, y = (section / 9 - 1) * 11 + .5 - cy;
        double z = (section / 3 % 3 - 1) * 11;
        int fx = SceneView.fx(exit), fz = SceneView.fz(exit);
        double depth = x * fx + z * fz, right = z * fx - x * fz;
        // Half of an 11-block section plus one block of margin at model boundaries.
        double radius = 6.5;
        double near = Math.max(0, depth - radius), far = Math.min(SceneView.RANGE, depth + radius);
        if (near > far) return false;
        return intersects(right, radius, lens.left, lens.right, lens.eyeX, near / lens.distance, far / lens.distance)
            && intersects(y, radius, lens.bottom, lens.top, lens.eyeY, near / lens.distance, far / lens.distance);
    }

    private static boolean intersects(double center, double radius, double lo, double hi, double eye, double near,
        double far) {
        double lower = lo + (lo - eye) * (lo < eye ? far : near);
        double upper = hi + (hi - eye) * (hi > eye ? far : near);
        return center + radius >= lower && center - radius <= upper;
    }
}
