package com.shiver.gct_additions.common.potions;

import com.shiver.gct_additions.Tags;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PotionDeferredEffects {
    private static final Map<World, ArrayDeque<Runnable>> PENDING = new IdentityHashMap<>();

    private PotionDeferredEffects() {
    }

    static void enqueue(World world, Runnable effect) {
        PENDING.computeIfAbsent(world, ignored -> new ArrayDeque<>()).add(effect);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        // World END occurs after every entity has finished iterating its potion map.
        ArrayDeque<Runnable> effects = PENDING.remove(event.world);
        if (effects != null) {
            effects.forEach(Runnable::run);
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            PENDING.remove(event.getWorld());
        }
    }
}
