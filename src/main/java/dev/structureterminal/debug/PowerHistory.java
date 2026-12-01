package dev.structureterminal.debug;

import java.math.BigInteger;
import java.util.Arrays;

/** Bounded tick history. Packet cost is independent of amperage; no iteration per amp. */
public final class PowerHistory {

    public static final int RETENTION = 24 * 60 * 60 * 20;
    private final Buckets seconds = new Buckets(20, 301);
    private final Buckets minutes = new Buckets(1200, 1441);
    private long start = Long.MIN_VALUE, latest = Long.MIN_VALUE;
    private BigInteger totalEU = BigInteger.ZERO, totalAmps = BigInteger.ZERO;

    public static final class Sample {

        public final long tick;
        public BigInteger amps = BigInteger.ZERO, eu = BigInteger.ZERO;

        Sample(long tick) {
            this.tick = tick;
        }

        void add(BigInteger energy, BigInteger current) {
            amps = amps.add(current);
            eu = eu.add(energy);
        }

    }

    public static final class Window {

        public BigInteger amps = BigInteger.ZERO, eu = BigInteger.ZERO;
        public int ticks;
        public long endTick;
        public int resolution;

        public String current() {
            return ratio(amps, BigInteger.valueOf(ticks));
        }

        public String voltage() {
            return ratio(eu, amps);
        }

        public String power() {
            return ratio(eu, BigInteger.valueOf(ticks));
        }

    }

    private static final class Buckets {

        final int resolution;
        final Sample[] data;

        Buckets(int resolution, int count) {
            this.resolution = resolution;
            data = new Sample[count];
        }

        Sample at(long tick) {
            long stamp = Math.floorDiv(tick, resolution);
            int index = (int) Math.floorMod(stamp, (long) data.length);
            Sample s = data[index];
            if (s == null || s.tick != stamp) data[index] = s = new Sample(stamp);
            return s;
        }

        void clear() {
            Arrays.fill(data, null);
        }
    }

    public void clear(long now) {
        seconds.clear();
        minutes.clear();
        start = latest = now;
        totalEU = totalAmps = BigInteger.ZERO;
    }

    public void touch(long now) {
        if (start == Long.MIN_VALUE || now < latest) clear(now);
        latest = now;
    }

    public void record(long now, long voltage, long amperage) {
        if (voltage <= 0 || amperage <= 0) return;
        touch(now);
        BigInteger a = BigInteger.valueOf(amperage);
        BigInteger energy = a.multiply(BigInteger.valueOf(voltage));
        seconds.at(now)
            .add(energy, a);
        minutes.at(now)
            .add(energy, a);
        totalAmps = totalAmps.add(a);
        totalEU = totalEU.add(energy);
    }

    /** Complete seconds/minutes only. Long windows end at the latest completed sampling boundary. */
    public Window window(long now, int duration) {
        if (duration < 20 || duration > RETENTION) throw new IllegalArgumentException("window");
        touch(now);
        Buckets buckets = duration <= 6000 ? seconds : minutes;
        if (duration % buckets.resolution != 0) throw new IllegalArgumentException("unaligned window");
        Window w = new Window();
        w.resolution = buckets.resolution;
        w.endTick = Math.floorDiv(now, buckets.resolution) * buckets.resolution;
        w.ticks = (int) Math.min(duration, Math.max(0, w.endTick - start));
        long end = Math.floorDiv(w.endTick, buckets.resolution);
        int count = (w.ticks + buckets.resolution - 1) / buckets.resolution;
        for (int i = 1; i <= count; i++) {
            long stamp = end - i;
            Sample s = buckets.data[(int) Math.floorMod(stamp, (long) buckets.data.length)];
            if (s == null || s.tick != stamp) continue;
            w.amps = w.amps.add(s.amps);
            w.eu = w.eu.add(s.eu);
        }
        return w;
    }

    public BigInteger totalEU() {
        return totalEU;
    }

    public BigInteger totalAmps() {
        return totalAmps;
    }

    public static String ratio(BigInteger n, BigInteger d) {
        return PowerDisplay.number(n, d);
    }

    public static String format(BigInteger value) {
        return PowerDisplay.number(value, BigInteger.ONE);
    }
}
