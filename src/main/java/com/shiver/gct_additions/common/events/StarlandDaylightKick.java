package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.common.world.dimension.WorldStarland;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class StarlandDaylightKick {
    private static final long DAY_LENGTH = 24000L;
    private static final long DAY_END = 12000L;

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) {
            return;
        }
        if (!(event.player instanceof EntityPlayerMP) || event.player.dimension != WorldStarland.DIMID) {
            return;
        }
        if (event.player.ticksExisted % 20 != 0) {
            return;
        }
        if (!isDaytime(event.player.world.getWorldTime())) {
            return;
        }

        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.isRiding()) {
            player.dismountRidingEntity();
        }
        if (player.isBeingRidden()) {
            player.removePassengers();
        }
        TeleporterDirect.transferToSpawn(player, 0);
    }

    private static boolean isDaytime(long worldTime) {
        return Math.floorMod(worldTime, DAY_LENGTH) <= DAY_END;
    }
}
