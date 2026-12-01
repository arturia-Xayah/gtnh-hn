package dev.structureterminal.debug;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/** Presentation only: all accounting and tier comparisons remain exact. */
public final class PowerDisplay {

    private static final String[] SUFFIX = { "M", "G", "T", "P", "E" };

    private PowerDisplay() {}

    public static String number(BigInteger numerator, BigInteger denominator) {
        if (denominator.signum() <= 0) return "0.00";
        BigDecimal value = new BigDecimal(numerator).divide(new BigDecimal(denominator), 12, RoundingMode.HALF_UP);
        BigDecimal magnitude = value.abs();
        if (magnitude.compareTo(BigDecimal.TEN.pow(6)) < 0) return value.setScale(2, RoundingMode.HALF_UP)
            .toPlainString();
        for (int i = 0; i < SUFFIX.length; i++) {
            int exponent = 6 + 3 * i;
            if (magnitude.compareTo(BigDecimal.TEN.pow(exponent + 3)) < 0) {
                BigDecimal scaled = value.movePointLeft(exponent)
                    .setScale(2, RoundingMode.HALF_UP);
                if (scaled.abs()
                    .compareTo(BigDecimal.valueOf(1000)) >= 0) {
                    if (i + 1 < SUFFIX.length) return scaled.movePointLeft(3)
                        .setScale(2, RoundingMode.HALF_UP)
                        .toPlainString() + " "
                        + SUFFIX[i + 1];
                    return scientific(value);
                }
                return scaled.toPlainString() + " " + SUFFIX[i];
            }
        }
        return scientific(value);
    }

    private static String scientific(BigDecimal value) {
        int exponent = value.precision() - value.scale() - 1;
        BigDecimal coefficient = value.movePointLeft(exponent)
            .setScale(2, RoundingMode.HALF_UP);
        if (coefficient.abs()
            .compareTo(BigDecimal.TEN) >= 0) {
            coefficient = coefficient.movePointLeft(1)
                .setScale(2, RoundingMode.HALF_UP);
            exponent++;
        }
        return coefficient.toPlainString() + "e" + exponent;
    }

    public static final class Equivalent {

        public final int tier;
        public final String amps;

        Equivalent(int tier, String amps) {
            this.tier = tier;
            this.amps = amps;
        }
    }

    /** Normalize mean packet energy to [0.5,2) A; ULV also permits values below 0.5. */
    public static Equivalent equivalent(BigInteger energy, BigInteger packets, long[] voltages, int maxTier) {
        if (packets.signum() <= 0 || energy.signum() < 0) return null;
        int tier = 0;
        BigInteger voltage = BigInteger.valueOf(voltages[0]);
        while (energy.compareTo(
            packets.multiply(voltage)
                .shiftLeft(1))
            >= 0) {
            tier++;
            voltage = tier <= maxTier ? BigInteger.valueOf(voltages[tier]) : voltage.shiftLeft(2);
        }
        String amps = new BigDecimal(energy).divide(new BigDecimal(packets.multiply(voltage)), 2, RoundingMode.HALF_UP)
            .toPlainString();
        return new Equivalent(tier, amps);
    }
}
