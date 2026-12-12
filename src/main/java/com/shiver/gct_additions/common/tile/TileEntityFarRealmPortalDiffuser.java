package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import com.shiver.gct_additions.common.entity.RiftPlagueSpawning;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumDifficulty;

public final class TileEntityFarRealmPortalDiffuser extends TileEntityFarRealmMachine implements ITickable {
    public static final int CAPACITY = 10000;
    public static final int COST = 2000;
    public static final int PULSE_TICKS = 16;
    private static final int RANGE = 4;
    @Nullable private UUID targetId;
    @Nullable private Vec3d pulseTarget;
    private long pulseStartTime;
    private boolean completing;

    public TileEntityFarRealmPortalDiffuser() { super(CAPACITY); }
    @Nullable public Vec3d getPulseTarget() { return pulseTarget; }
    public long getPulseStartTime() { return pulseStartTime; }
    public Vec3d getPulseOrigin() { return new Vec3d(pos).add(0.5D, 1.125D, 0.5D); }
    @Override public boolean canReceive() { return !completing; }

    public boolean startPulse() {
        if (world == null || world.isRemote || isInvalid() || completing || targetId != null
                || getEnergyStored() <= COST || world.getDifficulty() == EnumDifficulty.PEACEFUL) return false;
        EntityUnstableFarRealmRift rift = findRift(null);
        if (rift == null) return false;
        targetId = rift.getUniqueID();
        pulseTarget = center(rift);
        pulseStartTime = world.getTotalWorldTime();
        markDirty();
        sync();
        return true;
    }

    @Override public void update() {
        if (world == null || world.isRemote || isInvalid() || completing || targetId == null) return;
        if (getEnergyStored() <= COST) {
            targetId = null;
            pulseTarget = null;
            markDirty();
            sync();
            return;
        }
        if (world.getTotalWorldTime() - pulseStartTime < PULSE_TICKS) return;
        EntityUnstableFarRealmRift rift = findRift(targetId);
        completing = true;
        try {
            if (rift != null) RiftPlagueSpawning.summonFromDiffuser(rift,
                    () -> !isInvalid() && inRange(rift) && getEnergyStored() > COST, this::spawnWithEnergy);
        } finally {
            targetId = null;
            completing = false;
            markDirty();
            sync();
        }
    }

    private boolean spawnWithEnergy(EntityLiving creature) {
        if (getEnergyStored() <= COST || !consumeEnergy(COST)) return false;
        boolean spawned = false;
        try {
            spawned = world.spawnEntity(creature);
            return spawned;
        } finally {
            if (!spawned) addEnergy(COST);
        }
    }

    @Nullable
    private EntityUnstableFarRealmRift findRift(@Nullable UUID requested) {
        Vec3d machine = new Vec3d(pos).add(0.5D, 0.5D, 0.5D);
        EntityUnstableFarRealmRift nearest = null;
        double best = RANGE * RANGE;
        for (EntityUnstableFarRealmRift rift : world.getEntitiesWithinAABB(EntityUnstableFarRealmRift.class,
                new AxisAlignedBB(pos).grow(RANGE))) {
            if (rift.isDead || rift.getStage() != EntityUnstableFarRealmRift.SUSTAINED
                    || requested != null && !requested.equals(rift.getUniqueID())) continue;
            double distance = center(rift).squareDistanceTo(machine);
            if (distance <= best) {
                best = distance;
                nearest = rift;
            }
        }
        return nearest;
    }

    private boolean inRange(EntityUnstableFarRealmRift rift) {
        return center(rift).squareDistanceTo(new Vec3d(pos).add(0.5D, 0.5D, 0.5D)) <= RANGE * RANGE;
    }

    private static Vec3d center(EntityUnstableFarRealmRift rift) {
        return rift.getPositionVector().add(0, rift.getRiftHeight() * 0.5D, 0);
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(RANGE + 1); }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (targetId != null && !completing) tag.setUniqueId("PulseRift", targetId);
        if (pulseTarget != null && (targetId != null || world != null
                && world.getTotalWorldTime() - pulseStartTime <= PULSE_TICKS + 8)) {
            tag.setLong("PulseStart", pulseStartTime);
            tag.setDouble("PulseX", pulseTarget.x);
            tag.setDouble("PulseY", pulseTarget.y);
            tag.setDouble("PulseZ", pulseTarget.z);
        }
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        targetId = tag.hasUniqueId("PulseRift") ? tag.getUniqueId("PulseRift") : null;
        pulseStartTime = tag.getLong("PulseStart");
        pulseTarget = null;
        if (tag.hasKey("PulseX", 99) && tag.hasKey("PulseY", 99) && tag.hasKey("PulseZ", 99)) {
            Vec3d point = new Vec3d(tag.getDouble("PulseX"), tag.getDouble("PulseY"), tag.getDouble("PulseZ"));
            if (point.squareDistanceTo(new Vec3d(pos).add(0.5D, 0.5D, 0.5D)) <= RANGE * RANGE) pulseTarget = point;
        }
        if (pulseTarget == null) targetId = null;
    }
}
