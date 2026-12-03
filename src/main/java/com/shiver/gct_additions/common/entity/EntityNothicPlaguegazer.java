package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.events.SanityEvents;
import com.shiver.gct_additions.common.network.PlaguegazerBeamMessage;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import com.shiver.gct_additions.network.GctAdditionsNetwork;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry.TargetPoint;

/** A ranged nothic that warns along the exact line its piercing gaze will follow. */
public final class EntityNothicPlaguegazer extends EntityMob {
    public static final int CHARGE_TICKS = 30;
    public static final int FIRE_TICKS = 8;
    public static final int ATTACK_ANIMATION_TICKS = 50;
    public static final double BEAM_RANGE = 24.0D;
    public static final double EYE_HEIGHT = 1.5625D;
    public static final double EYE_FORWARD = 0.46875D;
    private static final int ATTACK_COOLDOWN_TICKS = 60;
    private static final double BEAM_RADIUS = 0.20D;
    private static final DataParameter<Integer> ATTACK_TICKS =
            EntityDataManager.createKey(EntityNothicPlaguegazer.class, DataSerializers.VARINT);
    private static final DataParameter<Float> LOCKED_YAW =
            EntityDataManager.createKey(EntityNothicPlaguegazer.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> LOCKED_PITCH =
            EntityDataManager.createKey(EntityNothicPlaguegazer.class, DataSerializers.FLOAT);
    private static final ResourceLocation LOOT_TABLE =
            new ResourceLocation(Tags.MOD_ID, "entities/nothic_plaguegazer");
    private final Set<UUID> struck = new HashSet<>();
    private int attackCooldown;
    @Nullable private EntityLivingBase chargeTarget;
    @Nullable private Vec3d beamStart;
    @Nullable private Vec3d beamDirection;
    @Nullable private Vec3d castPosition;

    public EntityNothicPlaguegazer(World world) {
        super(world);
        setSize(1.4F, 2.15F);
        experienceValue = 8;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(ATTACK_TICKS, 0);
        dataManager.register(LOCKED_YAW, 0.0F);
        dataManager.register(LOCKED_PITCH, 0.0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(2.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.27D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(32.0D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(6.0D);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new GazeAttackAI());
        tasks.addTask(5, new EntityAIWanderAvoidWater(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class,
                10, true, false, SanityEvents::canSanityTargetPlayer));
    }

    public int getAttackTicks() { return dataManager.get(ATTACK_TICKS); }
    public float getLockedYaw() { return dataManager.get(LOCKED_YAW); }
    public float getLockedPitch() { return dataManager.get(LOCKED_PITCH); }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotion() != PotionBluefire.potion && super.isPotionApplicable(effect);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return !PlagueFaction.isFriendlyDamage(this, source) && super.attackEntityFrom(source, amount);
    }

    @Override
    protected void updatePotionEffects() {
        PlagueFaction.clearBluefire(this);
        super.updatePotionEffects();
    }

    @Override
    public boolean isOnSameTeam(Entity other) {
        return PlagueFaction.areAllies(this, other) || super.isOnSameTeam(other);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        super.setAttackTarget(PlagueFaction.areAllies(this, target) ? null : target);
        if (PlagueFaction.areAllies(this, target)) getNavigator().clearPath();
    }

    @Override
    public void setRevengeTarget(EntityLivingBase target) {
        super.setRevengeTarget(PlagueFaction.areAllies(this, target) ? null : target);
    }

    @Override
    public float getEyeHeight() { return (float) EYE_HEIGHT; }

    /** The animation keeps the eye fixed here while the torso arches behind it. */
    public Vec3d getBeamOrigin() {
        float yaw = (getAttackTicks() > 0 ? getLockedYaw() : rotationYaw) * (float) Math.PI / 180.0F;
        return getPositionVector().add(-MathHelper.sin(yaw) * EYE_FORWARD, EYE_HEIGHT,
                MathHelper.cos(yaw) * EYE_FORWARD);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) { return false; }

    @Override
    public void onLivingUpdate() {
        if (!world.isRemote) updateGaze();
        super.onLivingUpdate();
    }

    private boolean validTarget(@Nullable EntityLivingBase target) {
        if (target == null || !target.isEntityAlive() || target.world != world || isOnSameTeam(target)) return false;
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            return !player.isSpectator() && !player.capabilities.isCreativeMode
                    && SanityEvents.canSanityTargetPlayer(player);
        }
        return true;
    }

    private boolean beginCharge(EntityLivingBase target) {
        if (!validTarget(target) || getDistanceSq(target) > BEAM_RANGE * BEAM_RANGE) return false;
        Vec3d aim = target.getPositionVector().add(0.0D, target.height * 0.65D, 0.0D);
        double dx = aim.x - posX, dz = aim.z - posZ;
        float yaw = (float) (MathHelper.atan2(-dx, dz) * 180.0D / Math.PI);
        dataManager.set(LOCKED_YAW, yaw);
        rotationYaw = yaw;
        Vec3d start = getBeamOrigin();
        Vec3d direction = aim.subtract(start).normalize();
        if (direction.lengthSquared() < 0.5D) return false;
        Vec3d visibleEnd = traceBeam(start, direction, start.distanceTo(aim));
        if (visibleEnd.squareDistanceTo(aim) > 0.05D) return false;
        dataManager.set(LOCKED_PITCH, (float) (-Math.asin(direction.y) * 180.0D / Math.PI));
        beamStart = start;
        beamDirection = direction;
        castPosition = getPositionVector();
        chargeTarget = target;
        struck.clear();
        dataManager.set(ATTACK_TICKS, ATTACK_ANIMATION_TICKS);
        navigator.clearPath();
        stopForCast();
        faceLocked();
        sendBeam(0, 6);
        playSound(SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK, 0.55F, 0.7F);
        return true;
    }

    private void updateGaze() {
        if (attackCooldown > 0) attackCooldown--;
        int remaining = getAttackTicks();
        if (remaining == 0) return;
        if (!isEntityAlive() || isAIDisabled() || isRiding() || isBeingRidden()
                || beamStart == null || beamDirection == null || castPosition == null
                || getPositionVector().squareDistanceTo(castPosition) > 0.25D
                || remaining > ATTACK_ANIMATION_TICKS - CHARGE_TICKS && !validTarget(chargeTarget)) {
            cancelGaze();
            return;
        }
        stopForCast();
        faceLocked();
        remaining--;
        dataManager.set(ATTACK_TICKS, remaining);
        int elapsed = ATTACK_ANIMATION_TICKS - remaining;
        if (elapsed < CHARGE_TICKS && elapsed % 5 == 0) sendBeam(0, 6);
        if (elapsed >= CHARGE_TICKS && elapsed < CHARGE_TICKS + FIRE_TICKS) {
            Vec3d end = traceBeam(beamStart, beamDirection, BEAM_RANGE);
            if (elapsed == CHARGE_TICKS) playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 0.9F, 0.7F);
            if ((elapsed - CHARGE_TICKS) % 2 == 0) {
                sendBeam(1, CHARGE_TICKS + FIRE_TICKS - elapsed, end);
            }
            strikeBeam(end);
        }
        if (elapsed == CHARGE_TICKS + FIRE_TICKS) sendBeam(2, 0);
        if (remaining == 0) {
            chargeTarget = null;
            beamStart = beamDirection = castPosition = null;
            struck.clear();
            attackCooldown = ATTACK_COOLDOWN_TICKS;
        }
    }

    private void stopForCast() {
        navigator.clearPath();
        moveForward = moveStrafing = 0.0F;
        motionX = motionZ = 0.0D;
    }

    private void faceLocked() {
        rotationYaw = renderYawOffset = rotationYawHead = getLockedYaw();
        rotationPitch = getLockedPitch();
        getLookHelper().setLookPosition(beamStart.x + beamDirection.x * BEAM_RANGE,
                beamStart.y + beamDirection.y * BEAM_RANGE, beamStart.z + beamDirection.z * BEAM_RANGE,
                180.0F, 180.0F);
    }

    /** Short, checked segments never let Minecraft's ray tracer load an absent chunk. */
    private Vec3d traceBeam(Vec3d start, Vec3d direction, double range) {
        Vec3d previous = start;
        int steps = Math.max(1, MathHelper.ceil(range * 4.0D));
        for (int i = 1; i <= steps; i++) {
            Vec3d next = start.add(direction.scale(range * i / steps));
            BlockPos min = new BlockPos(Math.min(previous.x, next.x), Math.min(previous.y, next.y), Math.min(previous.z, next.z));
            BlockPos max = new BlockPos(Math.max(previous.x, next.x), Math.max(previous.y, next.y), Math.max(previous.z, next.z));
            if (!world.isAreaLoaded(min, max) || !world.getWorldBorder().contains(new BlockPos(next))) return previous;
            RayTraceResult obstacle = world.rayTraceBlocks(previous, next, false, true, false);
            if (obstacle != null) return obstacle.hitVec;
            previous = next;
        }
        return previous;
    }

    private void strikeBeam(Vec3d end) {
        AxisAlignedBB area = new AxisAlignedBB(beamStart, end).grow(BEAM_RADIUS);
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (target == this || target instanceof EntityNothicPlaguegazer || !validTarget(target)
                    || struck.contains(target.getUniqueID())) continue;
            AxisAlignedBB hitbox = target.getEntityBoundingBox().grow(BEAM_RADIUS);
            if (!hitbox.contains(beamStart) && hitbox.calculateIntercept(beamStart, end) == null) continue;
            // A cast attempts each target once even when hurt resistance rejects it.
            struck.add(target.getUniqueID());
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
            if (target.attackEntityFrom(new EntityDamageSource("plague_gaze", this)
                    .setMagicDamage().setDamageBypassesArmor(), damage)) {
                target.addPotionEffect(new PotionEffect(PotionBluefire.potion, 80, 0, false, false));
            }
        }
    }

    private void sendBeam(int phase, int lifetime) {
        if (beamStart != null && beamDirection != null) {
            sendBeam(phase, lifetime, traceBeam(beamStart, beamDirection, BEAM_RANGE));
        }
    }

    private void sendBeam(int phase, int lifetime, Vec3d end) {
        if (!(world instanceof WorldServer)) return;
        GctAdditionsNetwork.CHANNEL.sendToAllAround(new PlaguegazerBeamMessage(world.provider.getDimension(),
                getEntityId(), beamStart, end, phase, lifetime), new TargetPoint(world.provider.getDimension(),
                posX, posY, posZ, 96.0D));
    }

    private void cancelGaze() {
        if (getAttackTicks() > 0) sendBeam(2, 0);
        dataManager.set(ATTACK_TICKS, 0);
        chargeTarget = null;
        beamStart = beamDirection = castPosition = null;
        struck.clear();
        attackCooldown = ATTACK_COOLDOWN_TICKS;
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        // A fresh warning is required after loading; saved attacks cannot fire unseen.
        cancelGaze();
    }

    @Override @Nullable
    protected ResourceLocation getLootTable() { return LOOT_TABLE; }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_ENDERMEN_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_ENDERMEN_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_ENDERMEN_DEATH; }

    @Override
    protected float getSoundPitch() { return super.getSoundPitch() * 0.8F; }

    private boolean retreatFrom(EntityLivingBase target) {
        double dx = posX - target.posX, dz = posZ - target.posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.001D) { dx = 0.0D; dz = 1.0D; }
        else { dx /= length; dz /= length; }
        for (int degrees : new int[] {0, 35, -35, 70, -70, 110, -110}) {
            double angle = degrees * Math.PI / 180.0D;
            double x = posX + (dx * Math.cos(angle) - dz * Math.sin(angle)) * 5.0D;
            double z = posZ + (dx * Math.sin(angle) + dz * Math.cos(angle)) * 5.0D;
            for (int dy : new int[] {0, 1, -1, 2, -2}) {
                double y = posY + dy;
                if (y < 1 || y + height >= world.getHeight()) continue;
                AxisAlignedBB stand = getEntityBoundingBox().offset(x - posX, dy, z - posZ);
                if (!world.isAreaLoaded(new BlockPos(stand.minX - 1, stand.minY - 1, stand.minZ - 1),
                        new BlockPos(stand.maxX + 1, stand.maxY + 1, stand.maxZ + 1))
                        || !world.getWorldBorder().contains(stand)
                        || !world.getCollisionBoxes(this, stand).isEmpty() || world.containsAnyLiquid(stand)
                        || world.getCollisionBoxes(this, stand.offset(0.0D, -0.1D, 0.0D)).isEmpty()) continue;
                if (navigator.tryMoveToXYZ(x, y, z, 1.2D)) return true;
            }
        }
        return false;
    }

    private final class GazeAttackAI extends EntityAIBase {
        private int pathDelay;
        private int nearTicks;
        private boolean retreatAvailable;

        GazeAttackAI() { setMutexBits(3); }

        @Override
        public boolean shouldExecute() { return getAttackTicks() > 0 || validTarget(getAttackTarget()); }

        @Override
        public boolean shouldContinueExecuting() { return shouldExecute(); }

        @Override
        public void resetTask() { navigator.clearPath(); pathDelay = nearTicks = 0; retreatAvailable = false; }

        @Override
        public void updateTask() {
            if (getAttackTicks() > 0) { stopForCast(); faceLocked(); return; }
            EntityLivingBase target = getAttackTarget();
            if (!validTarget(target)) return;
            getLookHelper().setLookPositionWithEntity(target, 35.0F, 35.0F);
            double distance = getDistanceSq(target);
            nearTicks = distance < 64.0D ? nearTicks + 1 : 0;
            if (--pathDelay <= 0) {
                pathDelay = 10;
                if (distance < 100.0D) retreatAvailable = retreatFrom(target);
                else if (distance > 16.0D * 16.0D || !getEntitySenses().canSee(target)) {
                    navigator.tryMoveToEntityLiving(target, 1.0D);
                } else navigator.clearPath();
            }
            if (attackCooldown == 0 && distance <= BEAM_RANGE * BEAM_RANGE
                    && (distance >= 64.0D || !retreatAvailable || nearTicks >= 20)
                    && getEntitySenses().canSee(target)) beginCharge(target);
        }
    }
}
