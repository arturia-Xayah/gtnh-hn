package dev.aeoptimizer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.data.IAEStack;
import dev.structureterminal.transfer.TransferSource;

@Mixin(targets = "appeng.tile.storage.TileChest$ChestMonitorHandler", remap = false)
public abstract class TransferChestMixin {

    @Inject(method = "injectItems", at = @At("HEAD"), cancellable = true)
    private void hn$skipSource(IAEStack<?> input, Actionable mode, BaseActionSource src,
        CallbackInfoReturnable<IAEStack<?>> ci) {
        if (src instanceof TransferSource && ((TransferSource) src).chestCell == (Object) this)
            ci.setReturnValue(input);
    }
}
