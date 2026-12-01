package dev.structureterminal.debug;

import static org.junit.Assert.*;

import java.math.BigInteger;

import org.junit.Test;

public class PowerDisplayTest {

    private static long[] voltages() {
        long[] v = new long[15];
        for (int i = 0; i < v.length; i++) v[i] = 8L << (2 * i);
        v[14] = 2147483640L;
        return v;
    }

    private static String number(String value) {
        return PowerDisplay.number(new BigInteger(value), BigInteger.ONE);
    }

    @Test
    public void decimalUnitsAndScientificCarry() {
        assertEquals("0.00", number("0"));
        assertEquals("999999.00", number("999999"));
        assertEquals("1.00 M", number("1000000"));
        assertEquals("1.23 M", number("1234567"));
        assertEquals("1.00 G", number("1000000000"));
        assertEquals("1.00 T", number("1000000000000"));
        assertEquals("1.00 P", number("1000000000000000"));
        assertEquals("1.00 E", number("1000000000000000000"));
        assertEquals("999.00 E", number("999000000000000000000"));
        assertEquals("1.00e21", number("1000000000000000000000"));
        assertEquals("1.00 G", number("999999999"));
        assertEquals("1.00e21", number("999999999999999999999"));
        assertEquals("1.00e25", number("9999999999999999999999999"));
        assertEquals("0.33", PowerDisplay.number(BigInteger.ONE, BigInteger.valueOf(3)));
    }

    @Test
    public void normalizedMeanVoltageExamplesAndBoundary() {
        long[] v = voltages();
        PowerDisplay.Equivalent eq = PowerDisplay.equivalent(BigInteger.valueOf(v[9]), BigInteger.ONE, v, 14);
        assertEquals(9, eq.tier);
        assertEquals("1.00", eq.amps);
        eq = PowerDisplay.equivalent(BigInteger.valueOf(v[9] / 2), BigInteger.ONE, v, 14);
        assertEquals(9, eq.tier);
        assertEquals("0.50", eq.amps);
        eq = PowerDisplay.equivalent(
            BigInteger.valueOf(v[10])
                .multiply(BigInteger.valueOf(14)),
            BigInteger.TEN,
            v,
            14);
        assertEquals(10, eq.tier);
        assertEquals("1.40", eq.amps);
        eq = PowerDisplay.equivalent(BigInteger.ONE, BigInteger.ONE, v, 14);
        assertEquals(0, eq.tier);
        assertEquals("0.13", eq.amps);
        assertNull(PowerDisplay.equivalent(BigInteger.ZERO, BigInteger.ZERO, v, 14));
    }

    @Test
    public void maxExtensionIsExactAndDoesNotOverflowLong() {
        long[] v = voltages();
        BigInteger max = BigInteger.valueOf(v[14]);
        for (int n = 0; n < 40; n++) {
            PowerDisplay.Equivalent eq = PowerDisplay.equivalent(max.shiftLeft(2 * n), BigInteger.ONE, v, 14);
            assertEquals(14 + n, eq.tier);
            assertEquals("1.00", eq.amps);
        }
        PowerDisplay.Equivalent eq = PowerDisplay.equivalent(
            BigInteger.valueOf(Long.MAX_VALUE)
                .pow(2),
            BigInteger.valueOf(Long.MAX_VALUE),
            v,
            14);
        assertTrue(eq.tier > 14);
    }

    @Test
    public void allNativeTierCentersAndEdges() {
        long[] v = voltages();
        for (int tier = 0; tier < 15; tier++) {
            assertEquals(tier, PowerDisplay.equivalent(BigInteger.valueOf(v[tier]), BigInteger.ONE, v, 14).tier);
            assertEquals(
                tier + 1,
                PowerDisplay.equivalent(
                    BigInteger.valueOf(v[tier])
                        .shiftLeft(1),
                    BigInteger.ONE,
                    v,
                    14).tier);
        }
    }
}
