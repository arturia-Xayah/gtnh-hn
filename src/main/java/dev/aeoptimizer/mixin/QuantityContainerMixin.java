package dev.aeoptimizer.mixin;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.tileentity.TileEntity;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.api.config.SecurityPermissions;
import appeng.container.AEBaseContainer;
import appeng.container.implementations.ContainerInterface;
import appeng.container.sync.ActionHandler;
import appeng.container.sync.StreamCodec;
import appeng.container.sync.handlers.BooleanSyncHandler;
import appeng.container.sync.handlers.LongSyncHandler;
import appeng.helpers.DualityInterface;
import appeng.helpers.IInterfaceHost;
import appeng.util.Platform;
import dev.aeoptimizer.quantity.QuantitySettings;
import io.netty.buffer.ByteBuf;

@Mixin(value = ContainerInterface.class, remap = false)
public abstract class QuantityContainerMixin extends AEBaseContainer implements QuantitySettings {

    @Shadow
    @Final
    private DualityInterface myDuality;
    @Unique
    private LongSyncHandler hn$qFlags, hn$qItems, hn$qFluids;
    @Unique
    private BooleanSyncHandler hn$qCard;
    @Unique
    private ActionHandler<long[]> hn$qApply;

    private QuantityContainerMixin(InventoryPlayer ip, Object anchor) {
        super(ip, anchor);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void hn$init(InventoryPlayer ip, IInterfaceHost host, CallbackInfo ci) {
        hn$qFlags = syncRegistrar().longS2C("hnQuantityFlags");
        hn$qItems = syncRegistrar().longS2C("hnQuantityItems");
        hn$qFluids = syncRegistrar().longS2C("hnQuantityFluids");
        hn$qCard = syncRegistrar().booleanS2C("hnQuantityCard");
        hn$qApply = syncRegistrar().actionC2S("hnQuantityApply", new StreamCodec<long[]>() {

            public void write(ByteBuf buf, long[] a) {
                buf.writeLong(a[0]);
                buf.writeLong(a[1]);
                buf.writeLong(a[2]);
            }

            public long[] read(ByteBuf buf) {
                return new long[] { buf.readLong(), buf.readLong(), buf.readLong() };
            }

            public String getTypeKey() {
                return "hn:quantity-limits-v1";
            }
        })
            .onServerAction(a -> { if (a[0] >= 0 && a[0] <= 15) setQuantityLimits((int) a[0], a[1], a[2]); });
    }

    @Inject(method = { "detectAndSendChanges", "func_75142_b" }, at = @At("HEAD"))
    private void hn$sync(CallbackInfo ci) {
        if (!Platform.isServer()) return;
        QuantitySettings s = (QuantitySettings) myDuality;
        hn$qFlags.set(s.quantityFlags());
        hn$qItems.set(s.quantityItems());
        hn$qFluids.set(s.quantityFluids());
        hn$qCard.set(s.hasQuantityCard());
    }

    public int quantityFlags() {
        return (int) hn$qFlags.get();
    }

    public long quantityItems() {
        return hn$qItems.get();
    }

    public long quantityFluids() {
        return hn$qFluids.get();
    }

    public boolean hasQuantityCard() {
        return hn$qCard.get();
    }

    public void setQuantityLimits(int flags, long items, long fluids) {
        if (flags < 0 || flags > 15 || items < 1 || fluids < 1) return;
        if (!Platform.isServer()) {
            hn$qApply.send(new long[] { flags, items, fluids });
            return;
        }
        EntityPlayer p = getInventoryPlayer().player;
        TileEntity tile = ((IInterfaceHost) myDuality.getHost()).getTileEntity();
        if (p.openContainer != (Object) this || !canInteractWith(p)
            || !hasAccess(SecurityPermissions.BUILD, false)
            || tile == null
            || tile.isInvalid()
            || p.worldObj != tile.getWorldObj()
            || p.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5) > 64
            || !((QuantitySettings) myDuality).hasQuantityCard()) return;
        ((QuantitySettings) myDuality).setQuantityLimits(flags, items, fluids);
    }
}
