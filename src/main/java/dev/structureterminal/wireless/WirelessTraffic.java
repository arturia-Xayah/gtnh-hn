package dev.structureterminal.wireless;

/** Fixed-size, lazy time buckets. No timer, grid scan or per-packet allocation. Runtime statistics only. */
public final class WirelessTraffic {

    private Buckets seconds, minutes, hours;

    public void record(long second, long voltage, long amps) {
        if (amps <= 0 || voltage <= 0) return;
        if (seconds == null) {
            seconds = new Buckets(1, 61);
            minutes = new Buckets(60, 61);
            hours = new Buckets(3600, 25);
        }
        double eu = (double) voltage * amps;
        seconds.record(second, eu, amps);
        minutes.record(second, eu, amps);
        hours.record(second, eu, amps);
    }

    /** [EU transferred, amp-packets transferred]; long windows have minute/hour resolution. */
    public double[] window(long second, int duration) {
        if (seconds == null) return new double[] { 0, 0 };
        return (duration <= 60 ? seconds : duration <= 3600 ? minutes : hours).sum(second, duration);
    }

    private static final class Buckets {

        final int resolution;
        final long[] stamps;
        final double[] eu, amps;

        Buckets(int resolution, int size) {
            this.resolution = resolution;
            stamps = new long[size];
            java.util.Arrays.fill(stamps, Long.MIN_VALUE);
            eu = new double[size];
            amps = new double[size];
        }

        void record(long second, double energy, long packets) {
            long stamp = Math.floorDiv(second, resolution);
            int i = (int) Math.floorMod(stamp, (long) stamps.length);
            if (stamps[i] != stamp) {
                stamps[i] = stamp;
                eu[i] = amps[i] = 0;
            }
            eu[i] += energy;
            amps[i] += packets;
        }

        double[] sum(long second, int duration) {
            long current = Math.floorDiv(second, resolution);
            long first = Math.floorDiv(second - duration + 1, resolution);
            double energy = 0, packets = 0;
            for (int i = 0; i < stamps.length; i++) if (stamps[i] >= first && stamps[i] <= current) {
                energy += eu[i];
                packets += amps[i];
            }
            return new double[] { energy, packets };
        }
    }
}
