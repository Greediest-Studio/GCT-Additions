package com.shiver.gct_additions.common.entity;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/** A persistent spatial tear. Passage and stabilization belong to a later stage. */
public final class EntityUnstableFarRealmRift extends Entity implements IEntityAdditionalSpawnData {
    private static final DataParameter<Float> HEIGHT = EntityDataManager.createKey(
            EntityUnstableFarRealmRift.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> WIDTH = EntityDataManager.createKey(
            EntityUnstableFarRealmRift.class, DataSerializers.FLOAT);
    private UUID eventId = new UUID(0L, 0L);
    private int riftIndex;
    private long formedTime;
    private int summonDelay = 300;

    public EntityUnstableFarRealmRift(World world) {
        super(world);
        noClip = true;
        isImmuneToFire = true;
        setNoGravity(true);
        setSize(0.7F, 4.0F);
        summonDelay = nextSummonDelay();
    }

    @Override
    protected void entityInit() {
        dataManager.register(HEIGHT, 4.0F);
        dataManager.register(WIDTH, 0.5F);
    }

    public void configure(UUID eventId, int index, long formedTime, float yaw, float height, float width) {
        this.eventId = eventId;
        this.riftIndex = index;
        this.formedTime = formedTime;
        this.rotationYaw = this.prevRotationYaw = yaw;
        dataManager.set(HEIGHT, MathHelper.clamp(height, 3.0F, 5.0F));
        dataManager.set(WIDTH, MathHelper.clamp(width, 0.3F, 0.7F));
        setSize(Math.max(0.7F, getRiftWidth()), getRiftHeight());
    }

    public UUID getEventId() { return eventId; }
    public int getRiftIndex() { return riftIndex; }
    public long getFormedTime() { return formedTime; }
    public float getRiftHeight() { return dataManager.get(HEIGHT); }
    public float getRiftWidth() { return dataManager.get(WIDTH); }

    @Override
    public void onUpdate() {
        super.onUpdate();
        motionX = motionY = motionZ = 0.0D;
        if (Math.abs(height - getRiftHeight()) > 0.001F) {
            setSize(0.7F, getRiftHeight());
        }
        if (!world.isRemote && --summonDelay <= 0) {
            summonDelay = nextSummonDelay();
            RiftPlagueSpawning.attempt(this);
        }
    }

    private int nextSummonDelay() { return 300 + rand.nextInt(101); }

    @Override public void move(MoverType type, double x, double y, double z) {}
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean canBePushed() { return false; }
    @Override public boolean canBeAttackedWithItem() { return false; }
    @Override public boolean isPushedByWater() { return false; }
    @Override public boolean isImmuneToExplosions() { return true; }
    @Override public boolean attackEntityFrom(DamageSource source, float amount) { return false; }
    @Override public boolean isBurning() { return false; }
    @Override public boolean canRenderOnFire() { return false; }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        configure(tag.hasUniqueId("ArcaneEvent") ? tag.getUniqueId("ArcaneEvent") : new UUID(0L, 0L),
                tag.getInteger("RiftIndex"), tag.getLong("FormedTime"), rotationYaw,
                tag.hasKey("RiftHeight") ? tag.getFloat("RiftHeight") : 4.0F,
                tag.hasKey("RiftWidth") ? tag.getFloat("RiftWidth") : 0.5F);
        // Persist remaining loaded time; reloading must not grant another summon.
        summonDelay = tag.hasKey("PlagueSummonDelay", 99)
                ? MathHelper.clamp(tag.getInteger("PlagueSummonDelay"), 0, 400) : nextSummonDelay();
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setUniqueId("ArcaneEvent", eventId);
        tag.setInteger("RiftIndex", riftIndex);
        tag.setLong("FormedTime", formedTime);
        tag.setFloat("RiftHeight", getRiftHeight());
        tag.setFloat("RiftWidth", getRiftWidth());
        tag.setInteger("PlagueSummonDelay", summonDelay);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(eventId.getMostSignificantBits()).writeLong(eventId.getLeastSignificantBits());
        buffer.writeInt(riftIndex).writeLong(formedTime);
        buffer.writeFloat(getRiftHeight()).writeFloat(getRiftWidth());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        UUID id = new UUID(buffer.readLong(), buffer.readLong());
        int index = buffer.readInt();
        long formed = buffer.readLong();
        configure(id, index, formed, rotationYaw, buffer.readFloat(), buffer.readFloat());
    }
}
