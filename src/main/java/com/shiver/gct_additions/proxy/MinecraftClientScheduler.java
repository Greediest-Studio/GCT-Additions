package com.shiver.gct_additions.proxy;

import com.shiver.gct_additions.common.network.ClientTasks;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public class MinecraftClientScheduler implements ClientTasks.Scheduler {
    @Override
    public void schedule(Runnable task) {
        Minecraft.getMinecraft().addScheduledTask(task);
    }

    @Override
    public World getClientWorld() {
        EntityPlayer player = Minecraft.getMinecraft().player;
        return player != null ? player.world : Minecraft.getMinecraft().world;
    }

    @Override
    public EntityPlayer getClientPlayer() {
        return Minecraft.getMinecraft().player;
    }
}
