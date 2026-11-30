package dev.aeoptimizer.mixin;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.config.AccessRestriction;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.data.IAEStack;
import dev.structureterminal.transfer.OutputContents;
import gregtech.common.tileentities.machines.outputme.base.MTEHatchOutputMEBase;
import gregtech.common.tileentities.machines.outputme.util.AECacheCounter;

@Mixin(value = MTEHatchOutputMEBase.class, remap = false)
public abstract class TransferOutputMixin<T extends IAEStack<T>> implements OutputContents<T> {

    @Shadow
    @Final
    private MTEHatchOutputMEBase.Environment<T> env;
    @Shadow
    @Final
    protected AECacheCounter<T> cache;
    @Unique
    private IMEInventory<T> hn$cell;
    @Unique
    private ItemStack hn$cellStack;

    // Keep the native notifying wrapper, including while the hatch has no AE cable.
    @Inject(method = "wrap", at = @At("RETURN"))
    private void hn$rememberCell(IMEInventoryHandler<?> handler, AccessRestriction access,
        CallbackInfoReturnable<?> ci) {
        if (access == AccessRestriction.READ_WRITE) {
            hn$cell = (IMEInventory<T>) ci.getReturnValue();
            hn$cellStack = env.getCellStack();
        }
    }

    public IMEInventory<T> hn$localCell() {
        return hn$cellStack == env.getCellStack() ? hn$cell : null;
    }

    public T hn$removeCached(T request) {
        long amount = Math.min(cache.get(request), request.getStackSize());
        if (amount <= 0) return null;
        cache.extract(request, amount);
        env.dispatchMarkDirty();
        env.notifyOutputSpaceChanged();
        return request.copy()
            .setStackSize(amount);
    }
}
