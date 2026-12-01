package dev.aeoptimizer.quantity;

public interface QuantitySettings {

    int ITEMS = 1, FLUIDS = 2, ITEM_EACH = 4, FLUID_EACH = 8;

    boolean hasQuantityCard();

    int quantityFlags();

    long quantityItems();

    long quantityFluids();

    void setQuantityLimits(int flags, long items, long fluids);
}
