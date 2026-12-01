package dev.aeoptimizer.mixin;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.helpers.DualityInterface;
import appeng.parts.p2p.PartP2PInterface;
import appeng.util.InventoryAdaptor;
import appeng.util.inv.AdaptorDualityInterface;
import dev.aeoptimizer.quantity.QuantityCard;
import dev.aeoptimizer.quantity.QuantityGate;
import dev.aeoptimizer.quantity.QuantitySettings;

@Mixin(value = DualityInterface.class, remap = false)
public abstract class QuantityDualityMixin implements QuantitySettings {

    @Unique
    private int hn$quantityFlags = 3;
    @Unique
    private long hn$quantityItems = 1, hn$quantityFluids = 1;

    public int quantityFlags() {
        return hn$quantityFlags;
    }

    public long quantityItems() {
        return hn$quantityItems;
    }

    public long quantityFluids() {
        return hn$quantityFluids;
    }

    public boolean hasQuantityCard() {
        DualityInterface d = (DualityInterface) (Object) this;
        return QuantityCard.TYPE != null && d.getInstalledUpgrades(QuantityCard.TYPE) > 0
            && !(d.getHost() instanceof PartP2PInterface);
    }

    public void setQuantityLimits(int flags, long items, long fluids) {
        if (flags < 0 || flags > 15 || items < 1 || fluids < 1) return;
        hn$quantityFlags = flags;
        hn$quantityItems = items;
        hn$quantityFluids = fluids;
        ((DualityInterface) (Object) this).saveChanges();
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void hn$save(NBTTagCompound n, CallbackInfo ci) {
        n.setInteger("hnQuantityFlags", hn$quantityFlags);
        n.setLong("hnQuantityItems", hn$quantityItems);
        n.setLong("hnQuantityFluids", hn$quantityFluids);
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void hn$load(NBTTagCompound n, CallbackInfo ci) {
        hn$quantityFlags = n.hasKey("hnQuantityFlags") ? n.getInteger("hnQuantityFlags") & 15 : 3;
        hn$quantityItems = Math.max(1, n.getLong("hnQuantityItems"));
        hn$quantityFluids = Math.max(1, n.getLong("hnQuantityFluids"));
    }

    @Inject(method = "inventoryCountsAsEmpty", at = @At("HEAD"), cancellable = true)
    private void hn$empty(TileEntity te, InventoryAdaptor ad, ForgeDirection side,
        CallbackInfoReturnable<Boolean> cir) {
        if (ad instanceof AdaptorDualityInterface) {
            Boolean empty = QuantityGate.empty(((AdaptorDualityInterface) ad).interfaceHost.getInterfaceDuality());
            if (empty != null) cir.setReturnValue(empty);
        }
    }
}
