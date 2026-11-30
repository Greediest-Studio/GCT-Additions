package com.shiver.gct_additions.common.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class ClientTasks {
    private static Scheduler scheduler = new NoopScheduler();

    private ClientTasks() {
    }

    public static void setScheduler(Scheduler scheduler) {
        ClientTasks.scheduler = scheduler;
    }

    public static void schedule(Runnable task) {
        scheduler.schedule(task);
    }

    public static World getClientWorld() {
        return scheduler.getClientWorld();
    }

    public static EntityPlayer getClientPlayer() {
        return scheduler.getClientPlayer();
    }

    public interface Scheduler {
        void schedule(Runnable task);

        World getClientWorld();

        EntityPlayer getClientPlayer();
    }

    private static final class NoopScheduler implements Scheduler {
        @Override
        public void schedule(Runnable task) {
        }

        @Override
        public World getClientWorld() {
            return null;
        }

        @Override
        public EntityPlayer getClientPlayer() {
            return null;
        }
    }
}
