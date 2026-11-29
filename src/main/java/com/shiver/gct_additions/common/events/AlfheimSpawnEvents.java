package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimVariants;
import com.shiver.gct_additions.common.world.dimension.WorldAlfheim;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class AlfheimSpawnEvents {
    private AlfheimSpawnEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        World world = event.getWorld();
        if (world.isRemote || !(world.provider instanceof WorldAlfheim.WorldProviderMod) || event.isSpawner()) {
            return;
        }
        BlockPos pos = new BlockPos(event.getX(), event.getY(), event.getZ());
        if (world.getBiome(pos) != BiomeAlfheimVariants.ELVEN_SEA) {
            return;
        }
        EntityLivingBase entity = event.getEntityLiving();
        if (!entity.isCreatureType(EnumCreatureType.WATER_CREATURE, false)
                && EntitySpawnPlacementRegistry.getPlacementForEntity(entity.getClass())
                        != EntityLiving.SpawnPlacementType.IN_WATER) {
            event.setResult(Event.Result.DENY);
        }
    }
}
