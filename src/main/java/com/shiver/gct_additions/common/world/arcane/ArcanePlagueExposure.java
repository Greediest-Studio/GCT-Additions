package com.shiver.gct_additions.common.world.arcane;

import com.shiver.gct_additions.common.entity.EntityRemnantWandering.RemnantWanderingEntity;
import com.shiver.gct_additions.common.entity.PlagueFaction;
import com.shiver.gct_additions.common.entity.PlaguechangedConversion;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData.Detonation;
import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldServer;

/** A passing wave is a one-shot exposure, distinct from standing in lingering bluefire. */
public final class ArcanePlagueExposure {
    public static final int BLUEFIRE_TICKS = 400;
    private static final String CONTACTS = "GctArcaneWaveContacts";

    private ArcanePlagueExposure() {}

    public static void advance(WorldServer world, ArcaneDetonationData data, Detonation event, double radius) {
        if (world.isRemote || world.provider.getDimension() != WorldWarpedRuin.DIMID
                || !event.plague || !event.detonated || event.cancelled || event.entityWaveComplete
                || world.getTotalWorldTime() < event.detonateTime || !Double.isFinite(radius)) return;
        double extent = event.radius + event.fringe;
        radius = Math.max(0.0D, Math.min(extent, radius));
        double previous = event.entityWaveRadius;
        if (previous < 0.0D) {
            // Never replay the inside of an old blast when loading an upgraded save.
            event.entityWaveRadius = radius;
        } else {
            double current = Math.max(previous, radius);
            double cx = event.center.getX() + 0.5D, cz = event.center.getZ() + 0.5D;
            // Snapshot only already loaded entities. Swept contact also works
            // when a fast creature finishes its movement outside the wave radius.
            for (Entity loaded : new ArrayList<>(world.loadedEntityList)) {
                if (!(loaded instanceof EntityLivingBase)) continue;
                EntityLivingBase entity = (EntityLivingBase) loaded;
                if (!entity.isEntityAlive() || PlagueFaction.isMember(entity) || alreadyTouched(entity, event)) continue;
                double distance = Math.hypot(entity.posX - cx, entity.posZ - cz);
                double before = Math.hypot(entity.prevPosX - cx, entity.prevPosZ - cz);
                double halfWidth = Math.max(0.15D, entity.width * 0.5D);
                // Swept movement also catches a creature running through a stationary front.
                if (Math.min(distance, before) - halfWidth > current
                        || Math.max(distance, before) + halfWidth < previous) continue;
                remember(entity, event);
                if (entity.getClass() == RemnantWanderingEntity.class) {
                    PlaguechangedConversion.convertImmediately((RemnantWanderingEntity) entity);
                } else {
                    entity.addPotionEffect(new PotionEffect(PotionBluefire.potion, BLUEFIRE_TICKS, 0, false, false));
                }
            }
            event.entityWaveRadius = current;
        }
        if (world.getTotalWorldTime() >= event.detonateTime + event.duration
                && event.entityWaveRadius >= extent - 0.001D) event.entityWaveComplete = true;
        if (previous != event.entityWaveRadius || event.entityWaveComplete) data.markDirty();
    }

    private static boolean alreadyTouched(EntityLivingBase entity, Detonation event) {
        NBTTagList contacts = entity.getEntityData().getTagList(CONTACTS, 10);
        for (int i = 0; i < contacts.tagCount(); i++) {
            NBTTagCompound entry = contacts.getCompoundTagAt(i);
            if (entry.hasUniqueId("Event") && event.id.equals(entry.getUniqueId("Event"))) return true;
        }
        return false;
    }

    private static void remember(EntityLivingBase entity, Detonation event) {
        NBTTagList contacts = entity.getEntityData().getTagList(CONTACTS, 10);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setUniqueId("Event", event.id);
        contacts.appendTag(entry);
        entity.getEntityData().setTag(CONTACTS, contacts);
    }
}
