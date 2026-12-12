package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.blocks.FarRealmEnergyNetwork;
import net.minecraft.tileentity.TileEntity;

public final class TileEntityFarRealmEnergyReceiver extends TileEntity {
    @Override public void onLoad() {
        super.onLoad();
        FarRealmEnergyNetwork.scheduleSupportCheck(this, FarRealmEnergyNetwork.RECEIVER);
    }
}
