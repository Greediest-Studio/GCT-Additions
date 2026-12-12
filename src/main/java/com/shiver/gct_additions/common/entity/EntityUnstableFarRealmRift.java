package com.shiver.gct_additions.common.entity;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import com.shiver.gct_additions.common.items.ItemPlagueflamePearl;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/** A persistent tear whose second stage is held open by two destructible crystals. */
public final class EntityUnstableFarRealmRift extends Entity implements IEntityAdditionalSpawnData {
    public static final int UNSTABLE = 0, EXPANDING = 1, SUSTAINED = 2, COLLAPSING = 3, FINISHED = 4;
    public static final int EXPANSION_TICKS = 100, COLLAPSE_TICKS = 80;
    public static final int SUMMON_GLOW_TICKS = 30, CRYSTAL_FORM_TICKS = 30, BEAM_FORM_TICKS = 20;
    public static final int STARTUP_TICKS = SUMMON_GLOW_TICKS + CRYSTAL_FORM_TICKS + BEAM_FORM_TICKS;
    public static final int SLOW_EXPANSION_TICKS = 120;
    private static final DataParameter<Float> HEIGHT = EntityDataManager.createKey(
            EntityUnstableFarRealmRift.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> WIDTH = EntityDataManager.createKey(
            EntityUnstableFarRealmRift.class, DataSerializers.FLOAT);
    private static final DataParameter<Integer> STAGE = EntityDataManager.createKey(EntityUnstableFarRealmRift.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> STAGE_TICKS = EntityDataManager.createKey(EntityUnstableFarRealmRift.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> STARTUP_SEQUENCE = EntityDataManager.createKey(EntityUnstableFarRealmRift.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Float> COLLAPSE_HEIGHT = EntityDataManager.createKey(EntityUnstableFarRealmRift.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> COLLAPSE_WIDTH = EntityDataManager.createKey(EntityUnstableFarRealmRift.class, DataSerializers.FLOAT);
    private UUID eventId = new UUID(0L, 0L);
    private static final byte DIFFUSER_SUMMON = 67;
    private static final int SUMMON_FLASH_TICKS = 9;
    private int summonFlashEndTick;
    private int riftIndex;
    private long formedTime;
    private int summonDelay = 300;
    private int destroyedCrystals;
    private boolean restoredEncounter;
    private boolean collapseExploded;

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
        dataManager.register(STAGE, UNSTABLE);
        dataManager.register(STAGE_TICKS, 0);
        dataManager.register(STARTUP_SEQUENCE, false);
        dataManager.register(COLLAPSE_HEIGHT, 6.0F);
        dataManager.register(COLLAPSE_WIDTH, 6.0F);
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
    public void flashForDiffuserSummon() {
        if (!world.isRemote) world.setEntityState(this, DIFFUSER_SUMMON);
    }

    @Override
    public void handleStatusUpdate(byte status) {
        if (status == DIFFUSER_SUMMON) summonFlashEndTick = ticksExisted + SUMMON_FLASH_TICKS;
        else super.handleStatusUpdate(status);
    }

    public float getSummonFlash(float partial) {
        return MathHelper.clamp((summonFlashEndTick - ticksExisted - partial) / SUMMON_FLASH_TICKS, 0, 1);
    }

    public int getRiftIndex() { return riftIndex; }
    public long getFormedTime() { return formedTime; }
    public float getRiftHeight() { return dataManager.get(HEIGHT); }
    public float getRiftWidth() { return dataManager.get(WIDTH); }
    public int getStage() { return dataManager.get(STAGE); }
    public int getStageTicks() { return dataManager.get(STAGE_TICKS); }
    public boolean hasStartupSequence() { return dataManager.get(STARTUP_SEQUENCE); }
    public int getOpeningDelay() { return hasStartupSequence() ? STARTUP_TICKS : 0; }
    public int getOpeningDuration() { return hasStartupSequence() ? SLOW_EXPANSION_TICKS : EXPANSION_TICKS; }

    public float getRenderHeight(float partial) { return shapeSize(partial, true); }
    public float getRenderWidth(float partial) { return shapeSize(partial, false); }

    private float shapeSize(float partial, boolean vertical) {
        float original = vertical ? getRiftHeight() : getRiftWidth();
        float enlarged = Math.max(6.0F, getRiftHeight() * 1.4F);
        if (getStage() == FINISHED) return 0;
        if (getStage() == COLLAPSING) {
            float p = MathHelper.clamp((getStageTicks() + partial) / COLLAPSE_TICKS, 0, 1);
            float start = dataManager.get(vertical ? COLLAPSE_HEIGHT : COLLAPSE_WIDTH);
            return start * (1 - p * p * (3 - 2 * p));
        }
        if (getStage() == SUSTAINED) return enlarged;
        if (getStage() == EXPANDING) {
            float p = MathHelper.clamp((getStageTicks() + partial - getOpeningDelay()) / getOpeningDuration(), 0, 1);
            return original + (enlarged - original) * p * p * (3 - 2 * p);
        }
        return original;
    }

    /** Anchors remain exactly four blocks to each side of the original tear plane. */
    public Vec3d getCrystalAnchor(int index) {
        double yaw = Math.toRadians(rotationYaw), sign = index == 0 ? -1 : 1;
        return getPositionVector().add(Math.cos(yaw) * 4.0D * sign, 0.25D, Math.sin(yaw) * 4.0D * sign);
    }

    public UUID getCrystalId(int index) {
        return UUID.nameUUIDFromBytes((getUniqueID() + ":plague_crystal:" + index).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() != ItemPlagueflamePearl.item) return false;
        if (world.isRemote) return true;
        if (startExpansion()) {
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.rift.charged"), true);
        } else {
            player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.rift.cannot_charge"), true);
        }
        return true;
    }

    public boolean startExpansion() {
        if (world.isRemote || world.provider.getDimension() != WorldWarpedRuin.DIMID || isDead) return false;
        restoreEncounter();
        if (getStage() != UNSTABLE) return false;
        EntityPlagueCrystal[] pair = new EntityPlagueCrystal[2];
        for (int i = 0; i < 2; i++) {
            pair[i] = makeCrystal(i);
            pair[i].setFormationAge(0);
            if (!clearCrystalSpace(pair[i])) return false;
        }
        if (!world.spawnEntity(pair[0])) return false;
        if (!world.spawnEntity(pair[1])) {
            pair[0].setDead();
            return false;
        }
        destroyedCrystals = 0;
        dataManager.set(STARTUP_SEQUENCE, true);
        dataManager.set(STAGE, EXPANDING);
        dataManager.set(STAGE_TICKS, 0);
        saveEncounter();
        return true;
    }

    private EntityPlagueCrystal makeCrystal(int index) {
        EntityPlagueCrystal crystal = new EntityPlagueCrystal(world);
        crystal.setUniqueId(getCrystalId(index));
        crystal.configure(this, index, getCrystalAnchor(index));
        if (hasStartupSequence() && getStage() == EXPANDING) crystal.setFormationAge(getStageTicks());
        return crystal;
    }

    private boolean clearCrystalSpace(EntityPlagueCrystal crystal) {
        AxisAlignedBB bounds = crystal.getEntityBoundingBox();
        BlockPos min = new BlockPos(bounds.minX - 1, bounds.minY, bounds.minZ - 1);
        BlockPos max = new BlockPos(bounds.maxX + 1, bounds.maxY, bounds.maxZ + 1);
        if (min.getY() < 1 || max.getY() >= world.getHeight()) return false;
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) {
            Chunk chunk = world.getChunkProvider().getLoadedChunk(x, z);
            if (chunk == null || !chunk.isTerrainPopulated() || chunk.unloadQueued) return false;
        }
        return world.getWorldBorder().contains(new BlockPos(bounds.minX, bounds.minY, bounds.minZ))
                && world.getWorldBorder().contains(new BlockPos(bounds.maxX, bounds.maxY, bounds.maxZ))
                && world.getCollisionBoxes(crystal, bounds).isEmpty() && !world.containsAnyLiquid(bounds)
                && world.checkNoEntityCollision(bounds, crystal);
    }

    public void onCrystalHit(int index) {
        if (world.isRemote || index < 0 || index > 1 || getStage() < EXPANDING || getStage() > SUSTAINED
                || (destroyedCrystals & 1 << index) != 0) return;
        if (rand.nextFloat() < 0.25F) RiftPlagueSpawning.attempt(this);
    }

    public void onCrystalDestroyed(int index) {
        if (world.isRemote || index < 0 || index > 1 || getStage() == UNSTABLE || getStage() >= COLLAPSING) return;
        destroyedCrystals |= 1 << index;
        RiftEncounterData.crystalDestroyed(world, getUniqueID(), index);
        if (destroyedCrystals == 3) beginCollapse();
        saveEncounter();
    }

    private void beginCollapse() {
        dataManager.set(COLLAPSE_HEIGHT, getRenderHeight(0));
        dataManager.set(COLLAPSE_WIDTH, getRenderWidth(0));
        dataManager.set(STAGE, COLLAPSING);
        dataManager.set(STAGE_TICKS, 0);
    }

    private void restoreEncounter() {
        if (restoredEncounter) return;
        restoredEncounter = true;
        NBTTagCompound record = RiftEncounterData.get(world).record(getUniqueID());
        int stage = MathHelper.clamp(record.getInteger("Stage"), UNSTABLE, FINISHED);
        if (stage > getStage() || stage == getStage() && record.getInteger("StageTicks") > getStageTicks()) readEncounter(record);
        destroyedCrystals |= record.getInteger("DestroyedCrystals") & 3;
        collapseExploded |= record.getBoolean("CollapseExploded");
        if (getStage() >= EXPANDING && getStage() < COLLAPSING && destroyedCrystals == 3) beginCollapse();
    }

    private void saveEncounter() {
        RiftEncounterData data = RiftEncounterData.get(world);
        NBTTagCompound record = data.record(getUniqueID());
        writeEncounter(record);
        data.markDirty();
    }

    private void writeEncounter(NBTTagCompound tag) {
        tag.setInteger("Stage", getStage());
        tag.setInteger("StageTicks", getStageTicks());
        tag.setBoolean("StartupSequence", hasStartupSequence());
        tag.setInteger("DestroyedCrystals", destroyedCrystals | tag.getInteger("DestroyedCrystals"));
        tag.setBoolean("CollapseExploded", collapseExploded);
        tag.setFloat("CollapseHeight", dataManager.get(COLLAPSE_HEIGHT));
        tag.setFloat("CollapseWidth", dataManager.get(COLLAPSE_WIDTH));
    }

    private void readEncounter(NBTTagCompound tag) {
        dataManager.set(STAGE, MathHelper.clamp(tag.getInteger("Stage"), UNSTABLE, FINISHED));
        dataManager.set(STAGE_TICKS, Math.max(0, tag.getInteger("StageTicks")));
        dataManager.set(STARTUP_SEQUENCE, tag.getBoolean("StartupSequence"));
        destroyedCrystals |= tag.getInteger("DestroyedCrystals") & 3;
        collapseExploded |= tag.getBoolean("CollapseExploded");
        if (tag.hasKey("CollapseHeight")) dataManager.set(COLLAPSE_HEIGHT, tag.getFloat("CollapseHeight"));
        if (tag.hasKey("CollapseWidth")) dataManager.set(COLLAPSE_WIDTH, tag.getFloat("CollapseWidth"));
    }

    private void maintainCrystals() {
        NBTTagCompound record = RiftEncounterData.get(world).record(getUniqueID());
        destroyedCrystals |= record.getInteger("DestroyedCrystals") & 3;
        if (destroyedCrystals == 3) { beginCollapse(); saveEncounter(); return; }
        if (!(world instanceof WorldServer)) return;
        for (int index = 0; index < 2; index++) {
            if ((destroyedCrystals & 1 << index) != 0) continue;
            if (((WorldServer) world).getEntityFromUuid(getCrystalId(index)) != null) continue;
            EntityPlagueCrystal crystal = makeCrystal(index);
            if (!clearCrystalSpace(crystal)) continue;
            if (record.hasKey("CrystalHealth" + index)) crystal.setHealth(record.getFloat("CrystalHealth" + index));
            if (crystal.getHealth() > 0) world.spawnEntity(crystal);
        }
    }

    private void finishCollapse() {
        if (!collapseExploded) {
            collapseExploded = true;
            saveEncounter();
            world.newExplosion(this, posX, posY + getRiftHeight() * 0.5D, posZ, 3.0F, false, false);
        }
        EntityPlaguechangedMaw maw = new EntityPlaguechangedMaw(world);
        maw.setUniqueId(UUID.nameUUIDFromBytes((getUniqueID() + ":collapse_maw").getBytes(StandardCharsets.UTF_8)));
        maw.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
        maw.addPotionEffect(new PotionEffect(PotionBluefire.potion, 200, 0));
        Entity existing = world instanceof WorldServer ? ((WorldServer) world).getEntityFromUuid(maw.getUniqueID()) : null;
        if (existing == null && !world.spawnEntity(maw)) return;
        dataManager.set(STAGE, FINISHED);
        saveEncounter();
        setDead();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        motionX = motionY = motionZ = 0.0D;
        if (Math.abs(height - getRiftHeight()) > 0.001F) {
            setSize(0.7F, getRiftHeight());
        }
        if (world.isRemote) return;
        restoreEncounter();
        if (getStage() == FINISHED) { setDead(); return; }
        if (getStage() == EXPANDING) {
            dataManager.set(STAGE_TICKS, getStageTicks() + 1);
            if (getStageTicks() >= getOpeningDelay() + getOpeningDuration()) {
                dataManager.set(STAGE, SUSTAINED);
                dataManager.set(STAGE_TICKS, 0);
                saveEncounter();
            }
        } else if (getStage() == COLLAPSING) {
            dataManager.set(STAGE_TICKS, Math.min(COLLAPSE_TICKS, getStageTicks() + 1));
            if (getStageTicks() == COLLAPSE_TICKS && (ticksExisted % 20 == 0 || !collapseExploded)) finishCollapse();
            if (!isDead && ticksExisted % 20 == 0) saveEncounter();
            return;
        }
        if (getStage() >= EXPANDING && ticksExisted % 20 == 0) { maintainCrystals(); saveEncounter(); }
        if (getStage() < COLLAPSING && --summonDelay <= 0) {
            summonDelay = nextSummonDelay();
            RiftPlagueSpawning.attempt(this);
        }
    }

    private int nextSummonDelay() { return 300 + rand.nextInt(101); }

    @Override public void move(MoverType type, double x, double y, double z) {}
    @Override public boolean canBeCollidedWith() { return !isDead; }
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
        readEncounter(tag);
        restoredEncounter = false;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setUniqueId("ArcaneEvent", eventId);
        tag.setInteger("RiftIndex", riftIndex);
        tag.setLong("FormedTime", formedTime);
        tag.setFloat("RiftHeight", getRiftHeight());
        tag.setFloat("RiftWidth", getRiftWidth());
        tag.setInteger("PlagueSummonDelay", summonDelay);
        writeEncounter(tag);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(eventId.getMostSignificantBits()).writeLong(eventId.getLeastSignificantBits());
        buffer.writeInt(riftIndex).writeLong(formedTime);
        buffer.writeFloat(getRiftHeight()).writeFloat(getRiftWidth());
        buffer.writeInt(getStage()).writeInt(getStageTicks());
        buffer.writeBoolean(hasStartupSequence());
        buffer.writeFloat(dataManager.get(COLLAPSE_HEIGHT)).writeFloat(dataManager.get(COLLAPSE_WIDTH));
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        UUID id = new UUID(buffer.readLong(), buffer.readLong());
        int index = buffer.readInt();
        long formed = buffer.readLong();
        configure(id, index, formed, rotationYaw, buffer.readFloat(), buffer.readFloat());
        dataManager.set(STAGE, MathHelper.clamp(buffer.readInt(), UNSTABLE, FINISHED));
        dataManager.set(STAGE_TICKS, Math.max(0, buffer.readInt()));
        dataManager.set(STARTUP_SEQUENCE, buffer.readBoolean());
        dataManager.set(COLLAPSE_HEIGHT, buffer.readFloat());
        dataManager.set(COLLAPSE_WIDTH, buffer.readFloat());
    }
}
