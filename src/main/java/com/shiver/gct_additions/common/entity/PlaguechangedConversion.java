package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityRemnantWandering.RemnantWanderingEntity;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Sustained bluefire changes a remnant without killing or looting its former body. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlaguechangedConversion {
    public static final int EXPOSURE_TICKS = 100;
    private static final int RETRY_TICKS = 20;
    private static final String EXPOSURE = "GctPlaguechangedExposure";
    private static final String RETRY = "GctPlaguechangedRetry";
    private static final String INSTANT = "GctPlaguechangedInstant";
    private static final Map<RemnantWanderingEntity, Integer> UPDATED_TICKS = new WeakHashMap<>();
    private static final String[] PRESERVED_TAGS = {
            "CustomName", "CustomNameVisible", "Silent", "Invulnerable", "Glowing", "Tags",
            "NoAI", "LeftHanded", "PersistenceRequired", "CanPickUpLoot",
            "ArmorItems", "HandItems", "ArmorDropChances", "HandDropChances"
    };

    private PlaguechangedConversion() {}

    /** Count before vanilla decrements the last remaining potion tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeLivingTick(LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof RemnantWanderingEntity
                && update((RemnantWanderingEntity) event.getEntityLiving()) && event.isCancelable()) {
            event.setCanceled(true);
        }
    }

    /** Returns true only after the original has been successfully replaced. */
    public static boolean update(RemnantWanderingEntity source) {
        if (!eligible(source)) return false;
        Integer updated = UPDATED_TICKS.get(source);
        if (updated != null && updated == source.ticksExisted) return false;
        UPDATED_TICKS.put(source, source.ticksExisted);
        NBTTagCompound progress = source.getEntityData();
        if (!progress.getBoolean(INSTANT)) {
            if (!source.isPotionActive(PotionBluefire.potion)) {
                progress.removeTag(EXPOSURE);
                progress.removeTag(RETRY);
                return false;
            }
            int exposure = Math.min(EXPOSURE_TICKS,
                    MathHelper.clamp(progress.getInteger(EXPOSURE), 0, EXPOSURE_TICKS) + 1);
            progress.setInteger(EXPOSURE, exposure);
            if (exposure < EXPOSURE_TICKS) return false;
        }
        int retry = MathHelper.clamp(progress.getInteger(RETRY), 0, RETRY_TICKS);
        if (retry > 0) {
            progress.setInteger(RETRY, retry - 1);
            if (retry > 1) return false;
        }
        return replace(source);
    }

    /** The detonation front transforms immediately, independently of potion exposure. */
    public static boolean convertImmediately(RemnantWanderingEntity source) {
        if (!eligible(source)) return false;
        // A canceled spawn must not lose the single contact with an advancing wave.
        // Persist this request so later ticks/reloads retry without needing bluefire.
        source.getEntityData().setBoolean(INSTANT, true);
        source.getEntityData().removeTag(RETRY);
        return replace(source);
    }

    private static boolean eligible(RemnantWanderingEntity source) {
        return !source.world.isRemote && source.isEntityAlive()
                && source.getClass() == RemnantWanderingEntity.class;
    }

    private static boolean replace(RemnantWanderingEntity source) {
        source.getEntityData().setInteger(RETRY, RETRY_TICKS);
        EntityPlaguechangedRaider raider = createReplacement(source);
        Entity mount = source.getRidingEntity();
        List<Entity> passengers = new ArrayList<>(source.getPassengers());
        Entity leashHolder = source.getLeashHolder();
        // A leash still being reconstructed from NBT cannot safely be detached.
        // Mount-event vetoes are likewise retried instead of deleting a passenger.
        if (source.getLeashed() && (leashHolder == null || mount != null)) return false;
        if (mount != null && (!ForgeEventFactory.canMountEntity(source, mount, false)
                || !ForgeEventFactory.canMountEntity(raider, mount, true))) return false;
        for (Entity passenger : passengers) {
            if (!ForgeEventFactory.canMountEntity(passenger, source, false)
                    || !ForgeEventFactory.canMountEntity(passenger, raider, true)) return false;
        }
        Team team = source.getTeam();
        if (!source.world.spawnEntity(raider)) return false;
        List<Entity> moved = new ArrayList<>();
        for (Entity passenger : passengers) {
            if (!passenger.startRiding(raider, true)) {
                rollback(source, raider, moved);
                return false;
            }
            moved.add(passenger);
        }
        if (mount != null && !raider.startRiding(mount, true)) {
            rollback(source, raider, moved);
            return false;
        }
        if (mount != null) source.dismountRidingEntity();
        if (leashHolder != null) {
            raider.setLeashHolder(leashHolder, true);
            source.clearLeashed(true, false);
        }
        if (team != null) {
            source.world.getScoreboard().addPlayerToTeam(raider.getCachedUniqueIdString(), team.getName());
            source.world.getScoreboard().removePlayerFromTeams(source.getCachedUniqueIdString());
        }
        // setDead does not run death loot or award experience, so equipment is
        // transferred exactly once and the new entity uses its own loot table.
        source.setDead();
        return true;
    }

    private static void rollback(RemnantWanderingEntity source, EntityPlaguechangedRaider raider, List<Entity> moved) {
        for (Entity passenger : moved) passenger.startRiding(source, true);
        raider.removePassengers();
        raider.dismountRidingEntity();
        // This failed candidate must never drop transferred equipment or loot.
        raider.setDead();
    }

    private static EntityPlaguechangedRaider createReplacement(RemnantWanderingEntity source) {
        EntityPlaguechangedRaider raider = new EntityPlaguechangedRaider(source.world);
        NBTTagCompound before = source.writeToNBT(new NBTTagCompound());
        NBTTagCompound after = raider.writeToNBT(new NBTTagCompound());
        for (String key : PRESERVED_TAGS) {
            if (before.hasKey(key)) after.setTag(key, before.getTag(key).copy());
        }
        // Keep compatible entity data, while starting a new conversion lifecycle.
        NBTTagCompound customData = source.getEntityData().copy();
        customData.removeTag(EXPOSURE);
        customData.removeTag(RETRY);
        customData.removeTag(INSTANT);
        after.setTag("ForgeData", customData);
        raider.readFromNBT(after);
        // addPotionEffect also installs attribute modifiers; copying only the
        // ActiveEffects NBT would leave speed/strength/health-boost ineffective.
        for (PotionEffect effect : source.getActivePotionEffects()) {
            if (effect.getPotion() != PotionBluefire.potion) raider.addPotionEffect(new PotionEffect(effect));
        }
        raider.setAbsorptionAmount(source.getAbsorptionAmount());
        raider.setLocationAndAngles(source.posX, source.posY, source.posZ, source.rotationYaw, source.rotationPitch);
        raider.renderYawOffset = source.renderYawOffset;
        raider.rotationYawHead = source.rotationYawHead;
        raider.prevRotationYawHead = source.prevRotationYawHead;
        raider.motionX = source.motionX;
        raider.motionY = source.motionY;
        raider.motionZ = source.motionZ;
        raider.onGround = source.onGround;
        raider.fallDistance = source.fallDistance;
        raider.setAir(source.getAir());
        float fraction = MathHelper.clamp(source.getHealth() / source.getMaxHealth(), 0.0F, 1.0F);
        raider.setHealth(raider.getMaxHealth() * fraction);
        EntityLivingBase target = source.getAttackTarget();
        if (target != null && target.isEntityAlive() && !PlagueFaction.areAllies(raider, target)
                && !source.isOnSameTeam(target) && !raider.isOnSameTeam(target)) raider.setAttackTarget(target);
        return raider;
    }
}
