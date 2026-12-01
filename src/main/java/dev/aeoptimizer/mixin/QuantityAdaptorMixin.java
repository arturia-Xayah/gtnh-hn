package dev.aeoptimizer.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.helpers.IInterfaceHost;
import appeng.util.inv.AdaptorDualityInterface;
import dev.aeoptimizer.quantity.QuantityGate;

/** Change only native emptiness checks: smart blocking's same-pattern bypass stays intact. */
@Mixin(value = AdaptorDualityInterface.class, remap = false)
public abstract class QuantityAdaptorMixin {

    @Shadow
    @Final
    public IInterfaceHost interfaceHost;

    @Inject(method = "containsItems", at = @At("HEAD"), cancellable = true)
    private void hn$contains(CallbackInfoReturnable<Boolean> cir) {
        Boolean empty = QuantityGate.empty(interfaceHost.getInterfaceDuality());
        if (empty != null) cir.setReturnValue(!empty);
    }
}
