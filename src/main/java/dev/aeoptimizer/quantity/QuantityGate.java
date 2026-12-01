package dev.aeoptimizer.quantity;

import appeng.api.config.AdvancedBlockingMode;
import appeng.api.config.Settings;
import appeng.api.config.Upgrades;
import appeng.helpers.DualityInterface;

public final class QuantityGate {

    /** Null keeps native behavior. True means logically empty for blocking, not physically empty. */
    public static Boolean empty(DualityInterface dual) {
        QuantitySettings s = (QuantitySettings) dual;
        if (!s.hasQuantityCard() || dual.getInstalledUpgrades(Upgrades.ADVANCED_BLOCKING) == 0
            || (s.quantityFlags() & 3) == 0) return null;
        if (!dual.getProxy()
            .isActive()) return false;
        boolean ignore = dual.getConfigManager()
            .getSetting(Settings.ADVANCED_BLOCKING_MODE) == AdvancedBlockingMode.DEFAULT;
        int flags = s.quantityFlags();
        return ((flags & QuantitySettings.ITEMS) == 0 || QuantityIndex
            .below(dual.getItemInventory(), s.quantityItems(), (flags & QuantitySettings.ITEM_EACH) != 0, ignore))
            && ((flags & QuantitySettings.FLUIDS) == 0 || QuantityIndex.below(
                dual.getFluidInventory(),
                s.quantityFluids(),
                (flags & QuantitySettings.FLUID_EACH) != 0,
                false));
    }
}
