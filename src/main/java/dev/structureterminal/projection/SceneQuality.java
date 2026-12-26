package dev.structureterminal.projection;

/** Per-projector render settings. Zero is Auto. Unrecognized values never become allocation sizes. */
public final class SceneQuality {

    private static final int[] FPS = { 0, 10, 15, 20, 30, 45, 60, 90, 120, 144 };
    private static final int[] EDGES = { 0, 256, 512, 768, 1024, 1536, 2048 };

    public static final SceneQuality AUTO = new SceneQuality(0, 0);
    public final int fps, edge;

    public SceneQuality(int fps, int edge) {
        this.fps = FPS[index(FPS, fps)];
        this.edge = EDGES[index(EDGES, edge)];
    }

    private static int index(int[] choices, int value) {
        for (int i = 0; i < choices.length; i++) if (choices[i] == value) return i;
        return 0;
    }

    private static int cycle(int[] choices, int value, boolean reverse) {
        return choices[(index(choices, value) + (reverse ? choices.length - 1 : 1)) % choices.length];
    }

    public SceneQuality nextFps(boolean reverse) {
        return new SceneQuality(cycle(FPS, fps, reverse), edge);
    }

    public SceneQuality nextEdge(boolean reverse) {
        return new SceneQuality(fps, cycle(EDGES, edge, reverse));
    }

    /** The scene texture is cached between deadlines, but the portal surface is still composited every frame. */
    public static final class Clock {

        private long lastFrame, next;
        private int rate = -1;
        private boolean rear;

        public boolean redraw(long frame, long nanos, boolean back, int fps) {
            if (rate >= 0 && lastFrame == frame) return false;
            lastFrame = frame;
            boolean reset = rate != fps || rear != back;
            rear = back;
            rate = fps;
            if (fps == 0) return true;
            long interval = 1_000_000_000L / fps;
            long late = nanos - next;
            if (!reset && late < 0) return false;
            // Keep fractional-frame lag for stable cadence. Never replay missed frames after a stall.
            next = (reset || late >= interval ? nanos : next) + interval;
            return true;
        }
    }
}
