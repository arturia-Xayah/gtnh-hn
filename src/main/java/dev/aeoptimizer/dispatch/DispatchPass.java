package dev.aeoptimizer.dispatch;

/** One funded CPU batch: a capped output cannot restart the same batch at the first port. */
public final class DispatchPass {

    private int next;
    private long remaining;

    public int next() {
        return next;
    }

    public long remaining() {
        return remaining;
    }

    public void resume(int cursor, long crafts) {
        next = Math.max(0, cursor);
        remaining = Math.max(0, crafts);
        if (remaining == 0) next = 0;
    }

    public long visit(int index, long maximum) {
        if (index < next) return 0;
        if (remaining == 0) remaining = maximum;
        next = index + 1;
        return Math.min(maximum, remaining);
    }

    public void accepted(long count) {
        if (count <= 0 || count > remaining) throw new IllegalArgumentException("Invalid dispatch count");
        remaining -= count;
        if (remaining == 0) next = 0;
    }
}
