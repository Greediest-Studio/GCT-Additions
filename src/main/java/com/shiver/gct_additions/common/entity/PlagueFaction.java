package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Bluefire-aligned aberrations share immunity and never acquire one another as enemies. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlagueFaction {
    private PlagueFaction() {}

    public static boolean isMember(@Nullable Entity entity) {
        return entity instanceof EntityBlueFlameBeholder.BlueFlameBeholderEntity
                || entity instanceof EntityZjarugoth.ZjarugothEntity
                || entity instanceof EntityPlaguechangedRaider
                || entity instanceof EntityNothicMindwarp
                || entity instanceof EntityNothicPlaguegazer
                || entity instanceof EntityPlaguechangedMaw;
    }

    public static boolean areAllies(@Nullable Entity first, @Nullable Entity second) {
        return isMember(first) && isMember(second);
    }

    public static boolean isFriendlyDamage(Entity victim, DamageSource source) {
        if (isMember(victim) && source.getImmediateSource() instanceof EntityPlagueMawFireball) return true;
        Entity attacker = source.getTrueSource();
        if (attacker == null) attacker = source.getImmediateSource();
        return areAllies(victim, attacker);
    }

    public static void clearBluefire(EntityLivingBase entity) {
        if (!entity.world.isRemote && isMember(entity) && entity.isPotionActive(PotionBluefire.potion)) {
            entity.removePotionEffect(PotionBluefire.potion);
        }
    }

    private static void clearFriendlyTargets(EntityLivingBase entity) {
        if (!isMember(entity)) return;
        if (areAllies(entity, entity.getRevengeTarget())) entity.setRevengeTarget(null);
        if (entity instanceof EntityLiving) {
            EntityLiving living = (EntityLiving) entity;
            if (areAllies(entity, living.getAttackTarget())) {
                living.setAttackTarget(null);
                living.getNavigator().clearPath();
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void preventFriendlyDamage(LivingAttackEvent event) {
        if (event.getEntityLiving().world.isRemote) return;
        if (isFriendlyDamage(event.getEntityLiving(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rejectFriendlyTarget(LivingSetAttackTargetEvent event) {
        if (!event.getEntityLiving().world.isRemote && areAllies(event.getEntityLiving(), event.getTarget())) {
            clearFriendlyTargets(event.getEntityLiving());
        }
    }

    @SubscribeEvent
    public static void repairOldState(LivingUpdateEvent event) {
        if (event.getEntityLiving().world.isRemote || !isMember(event.getEntityLiving())) return;
        clearBluefire(event.getEntityLiving());
        clearFriendlyTargets(event.getEntityLiving());
    }

    @SubscribeEvent
    public static void joined(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityLivingBase && isMember(event.getEntity())) {
            clearBluefire((EntityLivingBase) event.getEntity());
            clearFriendlyTargets((EntityLivingBase) event.getEntity());
        }
    }
}
