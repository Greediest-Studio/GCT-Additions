package com.shiver.gct_additions.common.tile;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntityLockableLoot;

/** 更新包可以包含尚未开启的战利品表；客户端只展示服务端同步来的物品。 */
public abstract class ServerLootInventory extends TileEntityLockableLoot {
    @Override
    public void fillWithLoot(@Nullable EntityPlayer player) {
        if (world != null && !world.isRemote) super.fillWithLoot(player);
    }
}
