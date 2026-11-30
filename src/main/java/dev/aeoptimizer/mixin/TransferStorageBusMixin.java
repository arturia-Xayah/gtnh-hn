package dev.aeoptimizer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.data.IAEStack;
import appeng.me.storage.MEInventoryHandler;
import appeng.me.storage.StorageBusInventoryHandler;
import dev.structureterminal.transfer.TransferSource;

@Mixin(value = MEInventoryHandler.class, remap = false)
public abstract class TransferStorageBusMixin {

    @Inject(method = "injectItems", at = @At("HEAD"), cancellable = true)
    private void hn$skipSource(IAEStack<?> input, Actionable mode, BaseActionSource src,
        CallbackInfoReturnable<IAEStack<?>> ci) {
        if (src instanceof TransferSource && (Object) this instanceof StorageBusInventoryHandler
            && ((StorageBusInventoryHandler<?>) (Object) this).getTarget()
                .tile() == ((TransferSource) src).tile)
            ci.setReturnValue(input);
    }
}
