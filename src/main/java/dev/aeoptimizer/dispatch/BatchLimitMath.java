package dev.aeoptimizer.dispatch;

import dev.structureterminal.util.AmountExpression;

public final class BatchLimitMath {

    private BatchLimitMath() {}

    /** Division before multiplication: even Long.MAX_VALUE limits cannot overflow. */
    public static long restrict(long batches, long limit, long perRecipe) {
        if (batches < 0 || limit < 0 || perRecipe <= 0) return 0;
        return limit == 0 ? batches : Math.min(batches, limit / perRecipe);
    }

    /** Decimal suffixes; fluid values always use mB, never buckets or fluid-packet counts. */
    public static long parse(String text) {
        java.math.BigDecimal amount = AmountExpression.decimal(text);
        if (amount.signum() < 0) throw new IllegalArgumentException("Negative limit");
        long limit = amount.setScale(0, java.math.RoundingMode.HALF_UP)
            .longValueExact();
        if (limit == 0 && amount.signum() != 0) throw new IllegalArgumentException("Limit rounds to zero");
        return limit;
    }
}
