package dev.aeoptimizer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import gregtech.api.metatileentity.implementations.MTEHatchInputBusCompressed;
import gregtech.common.inventory.AEInventory;

@Mixin(value = MTEHatchInputBusCompressed.class, remap = false)
public interface TransferCompressedInputAccess {

    @Accessor("inventory")
    AEInventory hn$realInventory();
}
