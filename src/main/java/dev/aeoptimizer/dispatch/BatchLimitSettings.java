package dev.aeoptimizer.dispatch;

/** Implemented by a sending interface's duality and its synchronized container. */
public interface BatchLimitSettings {

    long batchItemLimit();

    long batchFluidLimit();

    long batchCraftLimit();

    boolean hasBatchLimitCard();

    boolean batchLimitBlocked();

    void setBatchLimits(long items, long fluids, long crafts);

    void setBatchLimitBlocked(boolean blocked);
}
