package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.world.biome.StarlandBiomes;
import com.shiver.gct_additions.common.world.dimension.WorldStarland;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class StarlandAnimalSpawns {
    private StarlandAnimalSpawns() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        World world = event.getWorld();
        if (world.isRemote || !(world.provider instanceof WorldStarland.WorldProviderMod) || event.isSpawner()
                || event.getResult() != Event.Result.DEFAULT) {
            return;
        }
        EntityLivingBase entity = event.getEntityLiving();
        Class<?> type = entity.getClass();
        if (type != EntityPig.class && type != EntityCow.class && type != EntitySheep.class && type != EntityChicken.class) {
            return;
        }

        BlockPos pos = new BlockPos(event.getX(), event.getY(), event.getZ());
        Biome biome = world.getBiome(pos);
        if (!(biome instanceof StarlandBiomes)) {
            return;
        }
        boolean allowed = biome.getSpawnableList(EnumCreatureType.CREATURE).stream()
                .anyMatch(entry -> entry.entityClass == type);
        event.setResult(allowed && world.getBlockState(pos.down()).getBlock() == biome.topBlock.getBlock()
                ? Event.Result.ALLOW : Event.Result.DENY);
    }
}
