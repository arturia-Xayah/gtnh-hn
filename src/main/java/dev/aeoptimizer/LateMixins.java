package dev.aeoptimizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;

@LateMixin
public final class LateMixins implements ILateMixinLoader {

    public String getMixinConfig() {
        return "mixins.aeorderoptimizer.late.json";
    }

    public List<String> getMixins(Set<String> mods) {
        List<String> mixins = new ArrayList<>(
            Arrays.asList(
                "EmitterMonitorMixin",
                "QuantityMonitorMixin",
                "QuantityAdaptorMixin",
                "QuantityDualityMixin",
                "QuantityContainerMixin",
                "OutputBusOverflowMixin",
                "OutputHatchOverflowMixin",
                "OutputBufferOverflowMixin",
                "TransferOutputMixin",
                "TransferCompressedInputAccess",
                "TransferStorageBusMixin",
                "TransferChestMixin",
                "ItemOutputRoutingMixin",
                "FluidOutputRoutingMixin",
                "MixedInputFluidsMixin",
                "MixedOutputEitherMixin",
                "MixedOutputAliasMixin",
                "MixedOutputBuilderMixin",
                "MixedOutputMachineMixin",
                "MixedOutputSlotsMixin",
                "AdvancedEmitterMixin",
                "EmitterContainerMixin",
                "DualBusPartitionMixin",
                "KindLimitBusMixin",
                "BatchLimitContainerMixin",
                "BatchLimitUpgradeMixin",
                "P2PBatchLimitSlotMixin",
                "P2PBatchLimitRebindMixin",
                "PackedPartMixin",
                "IntegratedPatternDualityMixin",
                "IntegratedPatternSlotMixin",
                "PatternSlotAccessor",
                "PatternInventoryAccessor",
                "PatternTrackerAccessor",
                "IntegratedPatternTerminalMixin",
                "IntegratedPatternMemoryMixin",
                "CraftingGridMixin",
                "CpuMixin",
                "TaskProgressMixin",
                "SessionCountMixin",
                "DualityMixin",
                "CpuDiagnosticsMixin"));
        if (mods.contains("betterquesting")) mixins.add("BetterQuestingChapterMixin");
        if (mods.contains("neenergistics")) {
            mixins.add("NEIPatternPacketAccessor");
            mixins.add("NEIPatternRenameMixin");
        }
        if (FMLLaunchHandler.side()
            .isClient()) {
            if (mods.contains("NotEnoughItems")) mixins.add("client.MachineOwnerNEIMixin");
            if (mods.contains("Waila")) mixins.add("client.MachineOwnerWailaMixin");
            mixins.add("client.EmitterScreenMixin");
            mixins.add("client.DualBusScreenMixin");
            mixins.add("client.BatchLimitScreenMixin");
            mixins.add("client.InterfaceDispatchButtonsMixin");
            mixins.add("client.BatchLimitUpgradeTooltipMixin");
            mixins.add("client.TerminalRepoAccessor");
            mixins.add("client.IntegratedPatternViewMixin");
            mixins.add("client.ItemRepoAccessor");
            mixins.add("client.PatternInputMixin");
            mixins.add("client.PatternTooltipMixin");
            if (mods.contains("neenergistics")) mixins.add("client.AssemblyLineImportMixin");
        }
        return mixins;
    }
}
