package dev.structureterminal.transfer;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;

import appeng.api.networking.security.PlayerSource;
import appeng.api.storage.IMEInventory;

public final class TransferSource extends PlayerSource {

    public final TileEntity tile;
    public IMEInventory<?> chestCell;

    public TransferSource(EntityPlayer player, TileEntity tile) {
        super(player, null);
        this.tile = tile;
    }
}
