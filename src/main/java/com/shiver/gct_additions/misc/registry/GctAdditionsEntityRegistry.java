package com.shiver.gct_additions.misc.registry;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityAncientShoggoth;
import com.shiver.gct_additions.common.entity.EntityApocalypseCube;
import com.shiver.gct_additions.common.entity.EntityApocalypseHolder;
import com.shiver.gct_additions.common.entity.EntityApocalypseKnight;
import com.shiver.gct_additions.common.entity.EntityBligtz;
import com.shiver.gct_additions.common.entity.EntityBloodyShoggoth;
import com.shiver.gct_additions.common.entity.EntityBlueFlameBeholder;
import com.shiver.gct_additions.common.entity.EntityBeholder;
import com.shiver.gct_additions.common.entity.EntityBnatuz;
import com.shiver.gct_additions.common.entity.EntityBninz;
import com.shiver.gct_additions.common.entity.EntityBthdz;
import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth;
import com.shiver.gct_additions.common.entity.EntityElf;
import com.shiver.gct_additions.common.entity.EntityMixtureShoggoth;
import com.shiver.gct_additions.common.entity.EntityNothicMindwarp;
import com.shiver.gct_additions.common.entity.EntityNothicPlaguegazer;
import com.shiver.gct_additions.common.entity.EntityPlaguechangedRaider;
import com.shiver.gct_additions.common.entity.EntityPlaguechangedMaw;
import com.shiver.gct_additions.common.entity.EntityPlagueMawFireball;
import com.shiver.gct_additions.common.entity.EntityRemnantWandering;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import com.shiver.gct_additions.common.entity.EntityReversedElf;
import com.shiver.gct_additions.common.entity.EntityRottened;
import com.shiver.gct_additions.common.entity.EntityShadowBase;
import com.shiver.gct_additions.common.entity.EntityWeatherEyevil;
import com.shiver.gct_additions.common.entity.EntityWeatherWaterRod;
import com.shiver.gct_additions.common.entity.EntityZethur;
import com.shiver.gct_additions.common.entity.EntityZethurStormBall;
import com.shiver.gct_additions.common.entity.EntityZjarugoth;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

public final class GctAdditionsEntityRegistry {
    private static int nextEntityId = 1;

    private GctAdditionsEntityRegistry() {
    }

    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        registerWithLoot(event, EntityDarkerLesserShoggoth.DarkerLesserShoggothEntity.class,
                "darkerlessershoggoth", nextEntityId++, 128, 3, true, -16777216, -1);
        registerProjectile(event, EntityDarkerLesserShoggoth.DarkerLesserShoggothProjectileEntity.class,
                "entitybulletdarkerlessershoggoth", nextEntityId++, 64, 1, true);
        registerWithLoot(event, EntityAncientShoggoth.AncientShoggothEntity.class,
                "ancientshoggoth", nextEntityId++, 256, 3, true, -16777216, -16777216);
        registerWithLoot(event, EntityShadowBase.ShadowBaseEntity.class,
                "shadow_base", nextEntityId++, 64, 3, true, -16777216, -6750208);
        registerWithLoot(event, EntityRemnantWandering.RemnantWanderingEntity.class,
                "remnant_wandering", nextEntityId++, 256, 3, true, -13421773, -1);

        registerWithLoot(event, EntityApocalypseCube.ApocalypseCubeEntity.class,
                "apocalypse_cube", nextEntityId++, 64, 3, true, -6750208, -3407872);
        registerWithLoot(event, EntityBlueFlameBeholder.BlueFlameBeholderEntity.class,
                "blue_flame_beholder", nextEntityId++, 64, 3, true, -16777216, -16750951);
        registerElemental(event, EntityBligtz.BligtzEntity.class, "bligtz", nextEntityId++, -3355648, -205);
        registerProjectile(event, EntityBligtz.BligtzProjectileEntity.class,
                "entitybulletbligtz", nextEntityId++, 64, 1, true);
        registerWithLoot(event, EntityZjarugoth.ZjarugothEntity.class,
                "zjarugoth", nextEntityId++, 512, 3, true, -16777216, -16711681);

        registerElemental(event, EntityBninz.BninzEntity.class, "bninz", nextEntityId++, -16777216, -10066330);
        registerProjectile(event, EntityBninz.BninzProjectileEntity.class,
                "entitybulletbninz", nextEntityId++, 64, 1, true);
        register(event, EntityMixtureShoggoth.MixtureShoggothEntity.class,
                "mixture_shoggoth", nextEntityId++, 64, 3, true, -16777216, -16711681);
        registerElemental(event, EntityBthdz.BthdzEntity.class, "bthdz", nextEntityId++, -16776961, -13395457);
        registerProjectile(event, EntityBthdz.BthdzProjectileEntity.class,
                "entitybulletbthdz", nextEntityId++, 64, 1, true);
        register(event, EntityBloodyShoggoth.BloodyShoggothEntity.class,
                "bloody_shoggoth", nextEntityId++, 64, 3, true, -16777216, -16711681);
        registerElemental(event, EntityBnatuz.BnatuzEntity.class, "bnatuz", nextEntityId++, -16738048, -16751002);
        registerProjectile(event, EntityBnatuz.BnatuzProjectileEntity.class,
                "entitybulletbnatuz", nextEntityId++, 64, 1, true);

        registerWithLoot(event, EntityApocalypseKnight.ApocalypseKnightEntity.class,
                "apocalypse_knight", nextEntityId++, 128, 3, true, -16777216, -3407770);
        register(event, EntityRottened.RottenedEntity.class,
                "rottened", nextEntityId++, 64, 3, true, -6750004, -13434727);
        register(event, EntityZethur.ZethurEntity.class,
                "zethur", nextEntityId++, 256, 3, true, -16777216, -10066330);
        register(event, EntityWeatherEyevil.WeatherEyevilEntity.class,
                "weather_eyevil", nextEntityId++, 256, 3, true, -16763905, -16711681);
        register(event, EntityWeatherWaterRod.WeatherWaterRodEntity.class,
                "weather_water_rod", nextEntityId++, 64, 3, true, -16776961, -13369345);
        register(event, EntityApocalypseHolder.ApocalypseHolderEntity.class,
                "apocalypse_holder", nextEntityId++, 64, 3, true, -1, -1);
        register(event, EntityElf.ElfEntity.class,
                "elf", nextEntityId++, 64, 3, true, -1, -1);
        register(event, EntityReversedElf.ReversedElfEntity.class,
                "reversed_elf", nextEntityId++, 64, 3, true, -11534229, -5273345);
        if (net.minecraftforge.fml.common.Loader.isModLoaded("draconicevolution")) {
            registerProjectile(event, com.shiver.gct_additions.common.entity.EntityOrderGuardian.class,
                    "order_guardian", nextEntityId++, 256, 3, true);
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("abyssalcraft")) {
            register(event, com.shiver.gct_additions.common.entity.EntityActiveShoggoth.class,
                    "active_shoggoth", nextEntityId++, 128, 3, true, -16777216, -16711681);
        }
        registerProjectile(event, EntityZethurStormBall.class, "zethur_storm_ball", nextEntityId++, 128, 1, true);
        registerProjectile(event, EntityUnstableFarRealmRift.class, "unstable_far_realm_rift", nextEntityId++, 128, 20, false);
        registerWithLoot(event, EntityNothicMindwarp.class,
                "nothic_mindwarp", nextEntityId++, 96, 1, true, 0x152039, 0x42BDF5);
        registerWithLoot(event, EntityPlaguechangedRaider.class,
                "plaguechanged_raider", nextEntityId++, 96, 1, true, 0x172A3C, 0x36A9EC);
        registerWithLoot(event, EntityNothicPlaguegazer.class,
                "nothic_plaguegazer", nextEntityId++, 96, 1, true, 0x182D43, 0x72DBF4);
        registerWithLoot(event, EntityPlaguechangedMaw.class,
                "plaguechanged_maw", nextEntityId++, 128, 1, true, 0x283148, 0x5ED8FF);
        registerProjectile(event, EntityPlagueMawFireball.class,
                "plague_maw_fireball", nextEntityId++, 128, 1, true);
        registerProjectile(event, com.shiver.gct_additions.common.entity.EntityPlagueCrystal.class,
                "plague_crystal", nextEntityId++, 128, 1, false);
        LootTableList.register(id("entities/plague_crystal"));
        registerWithLoot(event, EntityBeholder.class,
                "beholder", Tags.MOD_ID + ".beholder", nextEntityId++, 96, 1, true, 0x583024, 0xDCA54A);
        registerWithLoot(event, com.shiver.gct_additions.common.entity.EntityTheMadMow.class,
                "the_mad_mow", nextEntityId++, 160, 1, true, 0x141D2B, 0x64E8FF);
    }

    private static void registerElemental(RegistryEvent.Register<EntityEntry> event, Class<? extends Entity> entityClass,
            String name, int id, int eggPrimary, int eggSecondary) {
        registerWithLoot(event, entityClass, name, id, 64, 3, true, eggPrimary, eggSecondary);
    }

    private static void registerWithLoot(RegistryEvent.Register<EntityEntry> event, Class<? extends Entity> entityClass,
            String name, int id, int trackingRange, int updateFrequency, boolean sendsVelocityUpdates,
            int eggPrimary, int eggSecondary) {
        registerWithLoot(event, entityClass, name, name, id, trackingRange, updateFrequency, sendsVelocityUpdates,
                eggPrimary, eggSecondary);
    }

    private static void registerWithLoot(RegistryEvent.Register<EntityEntry> event, Class<? extends Entity> entityClass,
            String name, String translationName, int id, int trackingRange, int updateFrequency,
            boolean sendsVelocityUpdates, int eggPrimary, int eggSecondary) {
        LootTableList.register(id("entities/" + name));
        register(event, entityClass, name, translationName, id, trackingRange, updateFrequency,
                sendsVelocityUpdates, eggPrimary, eggSecondary);
    }

    private static void register(RegistryEvent.Register<EntityEntry> event, Class<? extends Entity> entityClass,
            String name, int id, int trackingRange, int updateFrequency, boolean sendsVelocityUpdates,
            int eggPrimary, int eggSecondary) {
        register(event, entityClass, name, name, id, trackingRange, updateFrequency, sendsVelocityUpdates,
                eggPrimary, eggSecondary);
    }

    private static void register(RegistryEvent.Register<EntityEntry> event, Class<? extends Entity> entityClass,
            String name, String translationName, int id, int trackingRange, int updateFrequency,
            boolean sendsVelocityUpdates, int eggPrimary, int eggSecondary) {
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(entityClass)
                .id(id(name), id)
                .name(translationName)
                .tracker(trackingRange, updateFrequency, sendsVelocityUpdates)
                .egg(eggPrimary, eggSecondary)
                .build());
    }

    private static void registerProjectile(RegistryEvent.Register<EntityEntry> event, Class<? extends Entity> entityClass,
            String name, int id, int trackingRange, int updateFrequency, boolean sendsVelocityUpdates) {
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(entityClass)
                .id(id(name), id)
                .name(name)
                .tracker(trackingRange, updateFrequency, sendsVelocityUpdates)
                .build());
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(Tags.MOD_ID, name);
    }
}
