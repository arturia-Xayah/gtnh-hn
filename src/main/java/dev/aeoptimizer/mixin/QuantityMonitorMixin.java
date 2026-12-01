package dev.aeoptimizer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.data.IAEStack;
import appeng.me.cache.NetworkMonitor;
import dev.aeoptimizer.quantity.QuantityIndex;

@Mixin(value = NetworkMonitor.class, remap = false)
public abstract class QuantityMonitorMixin {

    @Inject(method = "injectItems", at = @At("RETURN"))
    private void hn$insert(IAEStack<?> key, Actionable mode, BaseActionSource source,
        CallbackInfoReturnable<IAEStack<?>> cir) {
        IAEStack<?> left = cir.getReturnValue();
        if (key != null && (left == null || left.getStackSize() < key.getStackSize()))
            QuantityIndex.changed((NetworkMonitor<?>) (Object) this, key, mode);
    }

    @Inject(method = "extractItems", at = @At("RETURN"))
    private void hn$extract(IAEStack<?> key, Actionable mode, BaseActionSource source,
        CallbackInfoReturnable<IAEStack<?>> cir) {
        IAEStack<?> extracted = cir.getReturnValue();
        if (extracted != null && extracted.getStackSize() > 0)
            QuantityIndex.changed((NetworkMonitor<?>) (Object) this, key, mode);
    }

    @Inject(method = "forceUpdate", at = @At("HEAD"))
    private void hn$invalidate(CallbackInfo ci) {
        QuantityIndex.invalidate((NetworkMonitor<?>) (Object) this);
    }
}
