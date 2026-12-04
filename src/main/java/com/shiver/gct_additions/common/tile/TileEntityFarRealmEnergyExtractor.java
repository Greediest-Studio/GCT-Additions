package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.energy.FarRealmEnergy;
import com.shiver.gct_additions.common.energy.IFarRealmEnergyStorage;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** One unit per loaded tick, irrespective of how many tears are in range. */
public final class TileEntityFarRealmEnergyExtractor extends TileEntityFarRealmMachine implements ITickable {
    public static final int CAPACITY = 100000;
    public static final double RANGE = 7;
    public static final int OUTPUT_PER_TICK = 100;
    @Nullable private UUID sourceRiftId;
    @Nullable private Vec3d sourceCenter;
    private long lastExtractionTime = -1;
    private int nextSide;
    private int ticks;

    public TileEntityFarRealmEnergyExtractor() { super(CAPACITY); }
    @Override public boolean canReceive() { return false; }
    @Override public boolean canExtract() { return true; }
    @Nullable public UUID getSourceRiftId() { return sourceRiftId; }
    @Nullable public Vec3d getSourceCenter() { return sourceCenter; }
    public long getLastExtractionTime() { return lastExtractionTime; }
    public Vec3d getCrystalTip() { return new Vec3d(pos).add(0.5D, 1.125D, 0.5D); }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        EntityUnstableFarRealmRift source = loadedSource();
        if (source == null || ticks % 20 == 0) source = nearestSource();
        UUID before = sourceRiftId;
        sourceRiftId = source == null ? null : source.getUniqueID();
        sourceCenter = source == null ? null : center(source);
        if (source != null && addEnergy(1) == 1) lastExtractionTime = world.getTotalWorldTime();
        transferToNeighbors();
        ticks++;
        boolean changed = (before == null) != (sourceRiftId == null) || before != null && !before.equals(sourceRiftId);
        if (changed) markDirty();
        if (ticks % 10 == 0 || changed) sync();
    }

    @Nullable
    private EntityUnstableFarRealmRift loadedSource() {
        if (sourceRiftId == null) return null;
        for (Entity entity : world.loadedEntityList) {
            if (sourceRiftId.equals(entity.getUniqueID()) && eligible(entity)) return (EntityUnstableFarRealmRift) entity;
        }
        return null;
    }

    @Nullable
    private EntityUnstableFarRealmRift nearestSource() {
        EntityUnstableFarRealmRift nearest = null;
        double best = RANGE * RANGE;
        for (Entity entity : world.loadedEntityList) {
            if (!eligible(entity)) continue;
            EntityUnstableFarRealmRift rift = (EntityUnstableFarRealmRift) entity;
            double distance = center(rift).squareDistanceTo(new Vec3d(pos).add(0.5, 0.5, 0.5));
            if (nearest == null || distance < best) { nearest = rift; best = distance; }
        }
        return nearest;
    }

    private boolean eligible(Entity entity) {
        if (!(entity instanceof EntityUnstableFarRealmRift) || entity.isDead) return false;
        EntityUnstableFarRealmRift rift = (EntityUnstableFarRealmRift) entity;
        return rift.getStage() < EntityUnstableFarRealmRift.COLLAPSING
                && center(rift).squareDistanceTo(new Vec3d(pos).add(0.5, 0.5, 0.5)) <= RANGE * RANGE;
    }

    private static Vec3d center(EntityUnstableFarRealmRift rift) {
        return rift.getPositionVector().add(0, rift.getRiftHeight() * 0.5D, 0);
    }

    private void transferToNeighbors() {
        int remaining = Math.min(OUTPUT_PER_TICK, getEnergyStored());
        int first = nextSide;
        nextSide = (nextSide + 1) % EnumFacing.VALUES.length;
        for (int i = 0; i < EnumFacing.VALUES.length && remaining > 0; i++) {
            EnumFacing direction = EnumFacing.VALUES[(first + i) % EnumFacing.VALUES.length];
            BlockPos adjacent = pos.offset(direction);
            if (!world.isBlockLoaded(adjacent)) continue;
            TileEntity tile = world.getTileEntity(adjacent);
            IFarRealmEnergyStorage target = FarRealmEnergy.find(tile, direction.getOpposite());
            if (target == null || target == this || !target.canReceive()) continue;
            int offered = Math.min(remaining, Math.max(0, target.receiveEnergy(remaining, true)));
            if (offered <= 0) continue;
            int accepted = Math.min(offered, Math.max(0, target.receiveEnergy(offered, false)));
            if (accepted > 0) { consumeEnergy(accepted); remaining -= accepted; }
        }
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(RANGE + 1); }
    @Override public double getMaxRenderDistanceSquared() { return 16384; }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("NextOutputSide", nextSide);
        tag.setLong("LastExtractionTime", lastExtractionTime);
        if (sourceRiftId != null) tag.setUniqueId("SourceRift", sourceRiftId);
        if (sourceCenter != null) {
            tag.setDouble("SourceX", sourceCenter.x); tag.setDouble("SourceY", sourceCenter.y); tag.setDouble("SourceZ", sourceCenter.z);
        }
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        nextSide = Math.floorMod(tag.getInteger("NextOutputSide"), EnumFacing.VALUES.length);
        lastExtractionTime = tag.hasKey("LastExtractionTime") ? tag.getLong("LastExtractionTime") : -1;
        sourceRiftId = tag.hasUniqueId("SourceRift") ? tag.getUniqueId("SourceRift") : null;
        sourceCenter = sourceRiftId != null && tag.hasKey("SourceX")
                ? new Vec3d(tag.getDouble("SourceX"), tag.getDouble("SourceY"), tag.getDouble("SourceZ")) : null;
        if (sourceCenter != null && (!Double.isFinite(sourceCenter.x) || !Double.isFinite(sourceCenter.y) || !Double.isFinite(sourceCenter.z))) {
            sourceRiftId = null; sourceCenter = null;
        }
    }
}
