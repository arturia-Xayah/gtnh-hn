package dev.structureterminal.util;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

import com.gtnewhorizon.gtnhlib.util.parsing.MathExpressionParser;

/** AE's crafting-amount grammar, with decimal arithmetic for integer quantities beyond double precision. */
public final class AmountExpression {

    public static final int LENGTH = 128;
    private static final MathContext DIVISION = new MathContext(80);
    private final String text;
    private int pos;

    private AmountExpression(String text) {
        this.text = text;
    }

    public static BigDecimal decimal(String input) {
        if (input == null || input.length() > LENGTH) throw invalid();
        String s = input.replace('（', '(')
            .replace('）', ')')
            .replace(" ", "")
            .replace("_", "")
            .toLowerCase(Locale.ROOT);
        if (s.isEmpty()) throw invalid();
        // Use a per-call context: the parser's NumberFormat and its result status are mutable.
        MathExpressionParser.Context context = new MathExpressionParser.Context().setErrorValue(Double.NaN);
        double check = MathExpressionParser.parse(s, context);
        if (!context.wasSuccessful() || !Double.isFinite(check)) throw invalid();
        AmountExpression parser = new AmountExpression(s.replace(",", ""));
        try {
            BigDecimal value = parser.read(0);
            if (parser.pos != parser.text.length()) throw invalid();
            return value;
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Amount out of range", ex);
        }
    }

    public static long whole(String text) {
        try {
            return decimal(text).setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Amount outside signed 64-bit range", ex);
        }
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid amount expression");
    }

    private char peek() {
        return pos < text.length() ? text.charAt(pos) : '\0';
    }

    private BigDecimal read(int minimum) {
        char c = peek();
        BigDecimal value;
        if (c == '+' || c == '-') {
            pos++;
            value = read(30);
            if (c == '-') value = value.negate();
        } else if (c == '(') {
            pos++;
            value = read(0);
            if (peek() != ')') throw invalid();
            pos++;
        } else {
            int start = pos;
            while (Character.isDigit(peek()) || peek() == '.') pos++;
            if (pos == start) throw invalid();
            value = new BigDecimal(text.substring(start, pos));
        }
        while (true) {
            c = peek();
            int multiplier = suffix(c);
            if (multiplier >= 0) {
                pos++;
                value = c == 't' || c == 'т' ? value.scaleByPowerOfTen(12)
                    : value.multiply(BigDecimal.valueOf(multiplier));
                continue;
            }
            int priority;
            switch (c) {
                case '+':
                case '-':
                    priority = 10;
                    break;
                case '(':
                case '*':
                case '/':
                    priority = 20;
                    break;
                case '^':
                    priority = 40;
                    break;
                case 'e':
                case 'е':
                    priority = 50;
                    break;
                default:
                    return value;
            }
            if (priority < minimum) return value;
            if (c != '(') pos++;
            BigDecimal right = read(c == '^' ? priority : priority + 1);
            switch (c) {
                case '+':
                    value = value.add(right);
                    break;
                case '-':
                    value = value.subtract(right);
                    break;
                case '/':
                    value = value.divide(right, DIVISION);
                    break;
                case '^':
                    value = power(value, right);
                    break;
                case 'e':
                case 'е':
                    value = value.multiply(power(BigDecimal.TEN, right));
                    break;
                default:
                    value = value.multiply(right);
            }
            if (Math.abs((long) value.scale()) > 1024 || value.precision() > 1024) throw invalid();
        }
    }

    private static BigDecimal power(BigDecimal base, BigDecimal exponent) {
        if (exponent.stripTrailingZeros()
            .scale() <= 0
            && exponent.abs()
                .compareTo(BigDecimal.valueOf(1024)) <= 0)
            return base.pow(exponent.intValue(), DIVISION);
        return BigDecimal.valueOf(Math.pow(base.doubleValue(), exponent.doubleValue()));
    }

    private static int suffix(char c) {
        switch (c) {
            case 'k':
            case 'к':
                return 1000;
            case 'm':
            case 'м':
                return 1000000;
            case 'b':
            case 'g':
            case 'г':
                return 1000000000;
            case 't':
            case 'т':
            case '%':
                return 1;
            case 's':
            case 'с':
                return 64;
            case 'i':
                return 144;
            default:
                return -1;
        }
    }
}
