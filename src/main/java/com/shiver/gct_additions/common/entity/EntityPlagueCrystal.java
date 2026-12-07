package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/** An anchored, ten-hit support crystal. Its beam sustains a charged planar tear. */
public final class EntityPlagueCrystal extends EntityLiving implements IEntityAdditionalSpawnData {
    public static final float MAX_HEALTH = 20.0F;
    public static final float DAMAGE_PER_HIT = MAX_HEALTH * 0.10F;
    public static final int HIT_INTERVAL = 10;
    public static final int PULSE_TICKS = 20;
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/plague_crystal");
    private static final UUID NO_PARENT = new UUID(0, 0);
    private static final DataParameter<Integer> PULSE = EntityDataManager.createKey(EntityPlagueCrystal.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> FORMATION_AGE = EntityDataManager.createKey(EntityPlagueCrystal.class, DataSerializers.VARINT);
    private UUID parentId = NO_PARENT;
    private int crystalIndex;
    private Vec3d anchor = Vec3d.ZERO;
    private Vec3d beamTarget = Vec3d.ZERO;
    private boolean anchored;
    private boolean destroyed;

    public EntityPlagueCrystal(World world) {
        super(world);
        setSize(0.8F, 2.2F);
        isImmuneToFire = true;
        setNoGravity(true);
        setNoAI(true);
        enablePersistence();
        experienceValue = 0;
    }

    @Override protected void initEntityAI() {}

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(PULSE, 0);
        dataManager.register(FORMATION_AGE, EntityUnstableFarRealmRift.STARTUP_TICKS);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(MAX_HEALTH);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
    }

    public void configure(EntityUnstableFarRealmRift parent, int index, Vec3d position) {
        parentId = parent.getUniqueID();
        crystalIndex = MathHelper.clamp(index, 0, 1);
        anchor = position;
        anchored = true;
        beamTarget = parent.getPositionVector().add(0, parent.getRiftHeight() * 0.5D, 0);
        setLocationAndAngles(position.x, position.y, position.z, parent.rotationYaw, 0);
        renderYawOffset = prevRenderYawOffset = parent.rotationYaw;
    }

    public UUID getParentId() { return parentId; }
    public int getCrystalIndex() { return crystalIndex; }
    public int getPulseTicks() { return dataManager.get(PULSE); }
    public Vec3d getAnchorPosition() { return anchored ? anchor : getPositionVector(); }
    public int getFormationAge() { return dataManager.get(FORMATION_AGE); }
    public void setFormationAge(int ticks) { dataManager.set(FORMATION_AGE, MathHelper.clamp(ticks, 0, EntityUnstableFarRealmRift.STARTUP_TICKS)); }
    public float getManifestation(float partial) {
        float t = MathHelper.clamp((getFormationAge() + partial - EntityUnstableFarRealmRift.SUMMON_GLOW_TICKS)
                / EntityUnstableFarRealmRift.CRYSTAL_FORM_TICKS, 0, 1);
        return t * t * (3 - 2 * t);
    }
    public float getConduitStrength(float partial) {
        float t = MathHelper.clamp((getFormationAge() + partial - EntityUnstableFarRealmRift.SUMMON_GLOW_TICKS
                - EntityUnstableFarRealmRift.CRYSTAL_FORM_TICKS) / EntityUnstableFarRealmRift.BEAM_FORM_TICKS, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public Vec3d getBeamTarget() {
        EntityUnstableFarRealmRift parent = loadedParent();
        // The tear expands about its original center, rather than its base.
        if (parent != null) beamTarget = parent.getPositionVector().add(0, parent.getRiftHeight() * 0.5D, 0);
        return beamTarget;
    }

    /** A rendering lookup must never load the parent rift's chunk. */
    @Nullable
    public EntityUnstableFarRealmRift getLoadedParentRift() { return loadedParent(); }

    @Nullable
    private EntityUnstableFarRealmRift loadedParent() {
        if (NO_PARENT.equals(parentId)) return null;
        if (world instanceof WorldServer) {
            Entity found = ((WorldServer) world).getEntityFromUuid(parentId);
            return found instanceof EntityUnstableFarRealmRift && !found.isDead ? (EntityUnstableFarRealmRift) found : null;
        }
        // The client UUID lookup does not have a public index. This reads only
        // entities already in its view and never requests a parent chunk.
        for (Entity found : world.loadedEntityList) {
            if (found instanceof EntityUnstableFarRealmRift && !found.isDead && parentId.equals(found.getUniqueID())) {
                return (EntityUnstableFarRealmRift) found;
            }
        }
        return null;
    }

    @Override
    public void onUpdate() {
        // Anchored supports do not run AI, gravity, fluid movement or collision
        // probes. Rendering animation is independent of the physical anchor.
        prevPosX = lastTickPosX = posX;
        prevPosY = lastTickPosY = posY;
        prevPosZ = lastTickPosZ = posZ;
        motionX = motionY = motionZ = 0;
        if (anchored) setPosition(anchor.x, anchor.y, anchor.z);
        if (hurtResistantTime > 0) hurtResistantTime--;
        if (hurtTime > 0) hurtTime--;
        if (!world.isRemote) {
            EntityUnstableFarRealmRift parent = loadedParent();
            if (parent != null) {
                setFormationAge(parent.hasStartupSequence() && parent.getStage() == EntityUnstableFarRealmRift.EXPANDING
                        ? parent.getStageTicks() : EntityUnstableFarRealmRift.STARTUP_TICKS);
            }
            if (getPulseTicks() > 0) dataManager.set(PULSE, getPulseTicks() - 1);
            if (wasDestroyed(world, parentId, crystalIndex)
                    || !NO_PARENT.equals(parentId) && RiftEncounterData.isFinished(world, parentId)) { setDead(); return; }
            if (!NO_PARENT.equals(parentId)) {
                NBTTagCompound record = RiftEncounterData.get(world).record(parentId);
                if (record.hasKey("CrystalHealth" + crystalIndex)) {
                    float savedHealth = record.getFloat("CrystalHealth" + crystalIndex);
                    if (savedHealth < getHealth()) setHealth(savedHealth);
                }
            }
            if (getHealth() <= 0 && !isDead) destroyCrystal(null);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (world.isRemote || isDead || destroyed || !isEntityAlive() || getManifestation(0) < 1 || isEntityInvulnerable(source)
                || source.isExplosion() || source.isFireDamage()
                || source.getTrueSource() == null && source.getImmediateSource() == null
                || hurtResistantTime > 0 || !Float.isFinite(amount) || amount <= 0
                || !ForgeHooks.onLivingAttack(this, source, DAMAGE_PER_HIT)) return false;
        hurtResistantTime = HIT_INTERVAL;
        maxHurtTime = hurtTime = 10;
        dataManager.set(PULSE, PULSE_TICKS);
        setHealth(Math.max(0, getHealth() - DAMAGE_PER_HIT));
        if (!NO_PARENT.equals(parentId)) RiftEncounterData.crystalHealth(world, parentId, crystalIndex, getHealth());
        if (getHealth() > 0) world.setEntityState(this, (byte) 2);
        EntityUnstableFarRealmRift parent = loadedParent();
        if (parent != null) parent.onCrystalHit(crystalIndex);
        if (getHealth() <= 0) destroyCrystal(source);
        return true;
    }

    private void destroyCrystal(@Nullable DamageSource source) {
        if (world.isRemote || destroyed || isDead) return;
        destroyed = true;
        if (!NO_PARENT.equals(parentId)) RiftEncounterData.crystalDestroyed(world, parentId, crystalIndex);
        EntityUnstableFarRealmRift parent = loadedParent();
        if (parent != null) parent.onCrystalDestroyed(crystalIndex);
        // No EntityLivingBase.onDeath or death-time update: the crystal and
        // its beam disappear immediately, without a falling corpse.
        playSound(getDeathSound(), getSoundVolume(), getSoundPitch());
        setDead();
        world.newExplosion(this, posX, posY + height * 0.5D, posZ, 1.5F, false, false);
        // Spawn loot after the blast so the crystal cannot destroy its own shards.
        if (source != null && (source.getTrueSource() != null || source.getImmediateSource() != null)
                && world.getGameRules().getBoolean("doMobLoot")) {
            if (source.getTrueSource() instanceof EntityPlayer) attackingPlayer = (EntityPlayer) source.getTrueSource();
            boolean playerHit = attackingPlayer != null;
            int looting = ForgeHooks.getLootingLevel(this, source.getTrueSource(), source);
            captureDrops = true;
            capturedDrops.clear();
            try { dropLoot(playerHit, looting, source); }
            finally { captureDrops = false; }
            if (!ForgeHooks.onLivingDrops(this, source, capturedDrops, looting, playerHit)) {
                for (EntityItem item : capturedDrops) world.spawnEntity(item);
            }
            capturedDrops.clear();
        }
    }

    /** Parent cleanup is a removal, not another destructive crystal hit. */
    public void discard() { setDead(); }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BLOCK_GLASS_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BLOCK_GLASS_BREAK; }
    @Override protected ResourceLocation getLootTable() { return LOOT_TABLE; }
    @Override public void onDeath(DamageSource source) { destroyCrystal(source); }
    @Override protected void onDeathUpdate() { if (!world.isRemote) destroyCrystal(null); }
    @Override protected boolean canDespawn() { return false; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPotionApplicable(PotionEffect effect) { return false; }
    @Override public void move(MoverType type, double x, double y, double z) {}
    @Override public void travel(float strafe, float vertical, float forward) {}
    @Override public void addVelocity(double x, double y, double z) {}
    @Override public boolean canBePushed() { return false; }
    @Override public boolean canBeCollidedWith() { return super.canBeCollidedWith() && getManifestation(0) >= 1; }
    @Override public boolean isPushedByWater() { return false; }
    @Override public boolean isImmuneToExplosions() { return true; }
    @Override public boolean isBurning() { return false; }
    @Override public boolean canRenderOnFire() { return false; }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setUniqueId("ParentRift", parentId);
        tag.setInteger("CrystalIndex", crystalIndex);
        writeVector(tag, "Anchor", getAnchorPosition());
        writeVector(tag, "BeamTarget", beamTarget);
        tag.setInteger("CrystalPulse", getPulseTicks());
        tag.setInteger("FormationAge", getFormationAge());
        tag.setInteger("CrystalHitCooldown", hurtResistantTime);
        tag.setBoolean("CrystalDestroyed", destroyed);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        parentId = tag.hasUniqueId("ParentRift") ? tag.getUniqueId("ParentRift") : NO_PARENT;
        crystalIndex = MathHelper.clamp(tag.getInteger("CrystalIndex"), 0, 1);
        anchor = readVector(tag, "Anchor", getPositionVector());
        beamTarget = readVector(tag, "BeamTarget", anchor);
        anchored = true;
        dataManager.set(PULSE, MathHelper.clamp(tag.getInteger("CrystalPulse"), 0, PULSE_TICKS));
        setFormationAge(tag.hasKey("FormationAge") ? tag.getInteger("FormationAge") : EntityUnstableFarRealmRift.STARTUP_TICKS);
        hurtResistantTime = MathHelper.clamp(tag.getInteger("CrystalHitCooldown"), 0, HIT_INTERVAL);
        destroyed = tag.getBoolean("CrystalDestroyed");
        setPosition(anchor.x, anchor.y, anchor.z);
        if (destroyed) setDead();
    }

    private static void writeVector(NBTTagCompound tag, String name, Vec3d value) {
        tag.setDouble(name + "X", value.x); tag.setDouble(name + "Y", value.y); tag.setDouble(name + "Z", value.z);
    }

    private static Vec3d readVector(NBTTagCompound tag, String name, Vec3d fallback) {
        if (!tag.hasKey(name + "X", 99)) return fallback;
        Vec3d value = new Vec3d(tag.getDouble(name + "X"), tag.getDouble(name + "Y"), tag.getDouble(name + "Z"));
        return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z) ? value : fallback;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(parentId.getMostSignificantBits()).writeLong(parentId.getLeastSignificantBits());
        buffer.writeInt(crystalIndex);
        buffer.writeInt(getFormationAge());
        for (Vec3d vector : new Vec3d[] {getAnchorPosition(), beamTarget}) {
            buffer.writeDouble(vector.x).writeDouble(vector.y).writeDouble(vector.z);
        }
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        parentId = new UUID(buffer.readLong(), buffer.readLong());
        crystalIndex = MathHelper.clamp(buffer.readInt(), 0, 1);
        setFormationAge(buffer.readInt());
        anchor = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        beamTarget = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        anchored = true;
        setPosition(anchor.x, anchor.y, anchor.z);
    }

    public static boolean wasDestroyed(World world, UUID parentId, int index) {
        if (world.isRemote || NO_PARENT.equals(parentId)) return false;
        return (RiftEncounterData.get(world).record(parentId).getInteger("DestroyedCrystals") & 1 << index) != 0;
    }
}
