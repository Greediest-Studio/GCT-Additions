package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.events.SanityEvents;
import com.shiver.gct_additions.common.potions.PotionStop;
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
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Five-block elite aberration with committed, visibly telegraphed attack windows. */
public class EntityPlaguechangedMaw extends EntityMob {
    public static final int IDLE = 0;
    public static final int MELEE = 1;
    public static final int SLAM = 2;
    public static final int VOLLEY = 3;
    public static final int BREATH = 4;
    public static final int MELEE_TICKS = 20;
    public static final int MELEE_IMPACT_TICK = 10;
    public static final int SLAM_TICKS = 50;
    public static final int SLAM_IMPACT_TICK = 32;
    public static final int VOLLEY_TICKS = 84;
    public static final int BREATH_TICKS = 100;
    public static final int BREATH_CHARGE_TICKS = 40;
    public static final int BREATH_END_TICK = 80;
    public static final double BREATH_RANGE = 28.0D;
    public static final float SLAM_RADIUS = 4.0F;
    public static final int STUN_TICKS = 60;
    private static final double MELEE_REACH = 4.2D;
    private static final double HEAD_PIVOT_Y = 58.0D / 16.0D;
    private static final double MOUTH_UP = 2.0D / 16.0D;
    private static final double MOUTH_FORWARD = 18.0D / 16.0D;
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/plaguechanged_maw");
    private static final ResourceLocation GIANT_STUN = new ResourceLocation("gctcore", "immobilized");
    private static final DataParameter<Integer> ACTION = EntityDataManager.createKey(EntityPlaguechangedMaw.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> ACTION_TICKS = EntityDataManager.createKey(EntityPlaguechangedMaw.class, DataSerializers.VARINT);
    private static final DataParameter<Float> LOCKED_YAW = EntityDataManager.createKey(EntityPlaguechangedMaw.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> LOCKED_PITCH = EntityDataManager.createKey(EntityPlaguechangedMaw.class, DataSerializers.FLOAT);
    private int recoveryCooldown;
    private int meleeCooldown;
    private int slamCooldown = 20;
    private int volleyCooldown = 80;
    private int breathCooldown;
    private int meleeSinceSlam;
    private boolean preferVolley;
    @Nullable private EntityLivingBase actionTarget;
    @Nullable private Vec3d volleyTarget;
    @Nullable private Vec3d castPosition;
    @Nullable private Vec3d slamCenter;

    public EntityPlaguechangedMaw(World world) {
        super(world);
        setSize(2.4F, 5.0F);
        stepHeight = 1.0F;
        isImmuneToFire = true;
        experienceValue = 30;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(ACTION, IDLE);
        dataManager.register(ACTION_TICKS, 0);
        dataManager.register(LOCKED_YAW, 0.0F);
        dataManager.register(LOCKED_PITCH, 0.0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(240.0D);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(8.0D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(12.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.24D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.85D);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new MawAttackAI());
        tasks.addTask(5, new EntityAIWanderAvoidWater(this, 0.7D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 12.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class,
                10, true, false, SanityEvents::canSanityTargetPlayer));
    }

    public int getAction() { return dataManager.get(ACTION); }
    /** Elapsed action time, starting at zero; shared directly with animation clips. */
    public int getActionTicks() { return dataManager.get(ACTION_TICKS); }
    public float getLockedYaw() { return dataManager.get(LOCKED_YAW); }
    public float getLockedPitch() { return dataManager.get(LOCKED_PITCH); }

    public float getMawScale() { return 1.0F; }
    public double getBreathRange() { return BREATH_RANGE; }
    public double getBreathRadius() { return PlagueMawAttacks.BREATH_RADIUS; }
    protected float getBreathDamage() { return 6.0F; }
    protected double getMeleeReach() { return MELEE_REACH; }
    protected float getSlamRadius() { return SLAM_RADIUS; }
    protected float getSlamDamage() { return 16.0F; }
    protected int getVolleyInterval() { return 6; }

    /** Minecraft pitch convention: negative angles raise the mouth towards the sky. */
    public float getHeadPitch() {
        if (getAction() == BREATH) return getLockedPitch();
        if (getAction() != VOLLEY) return 0.0F;
        int time = getActionTicks();
        float weight = time < 36 ? time / 36.0F : time > 66 ? (VOLLEY_TICKS - time) / 18.0F : 1.0F;
        weight = MathHelper.clamp(weight, 0.0F, 1.0F);
        return -70.0F * weight * weight * (3.0F - 2.0F * weight);
    }

    public Vec3d getMouthOrigin() {
        float yaw = (getAction() == IDLE ? rotationYaw : getLockedYaw()) * (float) Math.PI / 180.0F;
        double pitch = getHeadPitch() * Math.PI / 180.0D;
        double forward = MOUTH_FORWARD * Math.cos(pitch) + MOUTH_UP * Math.sin(pitch);
        double up = HEAD_PIVOT_Y + MOUTH_UP * Math.cos(pitch) - MOUTH_FORWARD * Math.sin(pitch);
        double scale = getMawScale();
        return getPositionVector().add(-MathHelper.sin(yaw) * forward * scale, up * scale, MathHelper.cos(yaw) * forward * scale);
    }

    public Vec3d getBreathDirection() {
        double yaw = getLockedYaw() * Math.PI / 180.0D;
        double pitch = getLockedPitch() * Math.PI / 180.0D;
        return new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    public Vec3d getBreathEnd() {
        return PlagueMawAttacks.trace(world, getMouthOrigin(), getBreathDirection(), getBreathRange());
    }

    @Override public float getEyeHeight() { return 4.0F * getMawScale(); }
    @Override public int getMaxSpawnedInChunk() { return 1; }
    @Override public boolean attackEntityAsMob(Entity target) { return false; }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return !PlagueFaction.isFriendlyDamage(this, source) && super.attackEntityFrom(source, amount);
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

    private boolean validTarget(@Nullable EntityLivingBase target) {
        if (target == null || target == this || target.world != world || !target.isEntityAlive() || isOnSameTeam(target)) return false;
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            return !player.isSpectator() && !player.capabilities.isCreativeMode && SanityEvents.canSanityTargetPlayer(player);
        }
        return true;
    }

    protected final boolean beginAction(int action, EntityLivingBase target) {
        if (world.isRemote || getAction() != IDLE || !validTarget(target) || isAIDisabled() || !isEntityAlive()) return false;
        Vec3d aim = target.getPositionVector().add(0.0D, target.height * 0.65D, 0.0D);
        Vec3d delta = aim.subtract(getPositionVector().add(0.0D, HEAD_PIVOT_Y * getMawScale(), 0.0D));
        float yaw = (float) (MathHelper.atan2(-delta.x, delta.z) * 180.0D / Math.PI);
        dataManager.set(LOCKED_YAW, yaw);
        dataManager.set(LOCKED_PITCH, 0.0F);
        dataManager.set(ACTION, action);
        dataManager.set(ACTION_TICKS, 0);
        if (action == BREATH) {
            // Refine once after rotating the mouth, so the locked aim and visible
            // emission point agree even for targets below the tall creature.
            for (int i = 0; i < 3; i++) {
                Vec3d direction = aim.subtract(getMouthOrigin()).normalize();
                dataManager.set(LOCKED_PITCH, (float) (-Math.asin(MathHelper.clamp(direction.y, -1.0D, 1.0D)) * 180.0D / Math.PI));
            }
        }
        actionTarget = target;
        volleyTarget = target.getPositionVector();
        castPosition = getPositionVector();
        double radians = yaw * Math.PI / 180.0D;
        double slamOffset = 2.25D * getMawScale();
        slamCenter = getPositionVector().add(-Math.sin(radians) * slamOffset, 0.0D, Math.cos(radians) * slamOffset);
        stopForAction();
        faceLocked();
        playSound(action == MELEE ? SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP : SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK,
                action == MELEE ? 0.8F : 1.1F, action == MELEE ? 0.55F : 0.45F);
        return true;
    }

    @Override
    public void onLivingUpdate() {
        if (!world.isRemote) updateCombat();
        super.onLivingUpdate();
    }

    private void updateCombat() {
        if (recoveryCooldown > 0) recoveryCooldown--;
        if (meleeCooldown > 0) meleeCooldown--;
        if (slamCooldown > 0) slamCooldown--;
        if (volleyCooldown > 0) volleyCooldown--;
        if (breathCooldown > 0) breathCooldown--;
        if (getAction() == IDLE) return;
        if (!isEntityAlive() || isAIDisabled() || isRiding() || isBeingRidden() || castPosition == null
                || getPositionVector().squareDistanceTo(castPosition) > 1.5D * 1.5D) {
            cancelAction();
            return;
        }
        stopForAction();
        faceLocked();
        int elapsed = getActionTicks() + 1;
        dataManager.set(ACTION_TICKS, elapsed);
        int action = getAction();
        if (action == MELEE && elapsed == MELEE_IMPACT_TICK) meleeImpact();
        if (action == SLAM) {
            if (elapsed < SLAM_IMPACT_TICK && elapsed % 4 == 0) warnSlam();
            if (elapsed == SLAM_IMPACT_TICK) slamImpact();
        }
        if (action == VOLLEY && elapsed >= 40 && elapsed <= 64 && (elapsed - 40) % getVolleyInterval() == 0 && volleyTarget != null) {
            PlagueMawAttacks.launchVolley(world, this, getMouthOrigin(), volleyTarget, (elapsed - 40) / getVolleyInterval());
        }
        if (action == BREATH) {
            if (elapsed < BREATH_CHARGE_TICKS && elapsed % 4 == 0) warnBreath();
            if (elapsed == BREATH_CHARGE_TICKS) playSound(SoundEvents.ENTITY_ENDERDRAGON_GROWL, 1.1F, 0.7F);
            if (elapsed >= BREATH_CHARGE_TICKS && elapsed < BREATH_END_TICK && (elapsed - BREATH_CHARGE_TICKS) % 10 == 0) {
                PlagueMawAttacks.breath(world, this, getMouthOrigin(), getBreathDirection());
            }
        }
        int duration;
        switch (action) {
            case MELEE: duration = MELEE_TICKS; break;
            case SLAM: duration = SLAM_TICKS; break;
            case VOLLEY: duration = VOLLEY_TICKS; break;
            case BREATH: duration = BREATH_TICKS; break;
            default: duration = updateSpecialAction(action, elapsed);
        }
        if (elapsed >= duration) finishAction(action);
    }

    protected boolean trySpecialAction(EntityLivingBase target, double distanceSq) { return false; }
    protected int updateSpecialAction(int action, int elapsed) { return 0; }

    private void stopForAction() {
        navigator.clearPath();
        moveForward = moveStrafing = 0.0F;
        motionX *= 0.25D;
        motionZ *= 0.25D;
    }

    private void faceLocked() {
        rotationYaw = renderYawOffset = rotationYawHead = getLockedYaw();
        rotationPitch = 0.0F;
        Vec3d direction = getBreathDirection();
        Vec3d point = getMouthOrigin().add(direction.scale(24.0D));
        getLookHelper().setLookPosition(point.x, point.y, point.z, 180.0F, 180.0F);
    }

    private void meleeImpact() {
        EntityLivingBase target = actionTarget;
        if (!validTarget(target) || getDistanceSq(target) > getMeleeReach() * getMeleeReach()
                || Math.abs(target.posY - posY) > 3.0D * getMawScale() || !withinArc(target, 70.0D) || !clearTo(target)) return;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        if (target.attackEntityFrom(DamageSource.causeMobDamage(this), damage)) {
            target.knockBack(this, 0.7F, posX - target.posX, posZ - target.posZ);
            target.velocityChanged = true;
            playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 0.5F);
        }
    }

    private boolean withinArc(EntityLivingBase target, double degrees) {
        double dx = target.posX - posX, dz = target.posZ - posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.001D) return true;
        double yaw = getLockedYaw() * Math.PI / 180.0D;
        return (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / length >= Math.cos(degrees * Math.PI / 180.0D);
    }

    private boolean clearTo(EntityLivingBase target) {
        Vec3d from = getPositionVector().add(0.0D, 1.0D, 0.0D);
        Vec3d to = target.getPositionVector().add(0.0D, Math.min(1.0D, target.height * 0.5D), 0.0D);
        return PlagueMawAttacks.trace(world, from, to.subtract(from).normalize(), from.distanceTo(to)).squareDistanceTo(to) < 0.05D;
    }

    private void warnSlam() {
        if (!(world instanceof WorldServer) || slamCenter == null) return;
        WorldServer server = (WorldServer) world;
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12.0D;
            server.spawnParticle(EnumParticleTypes.SPELL_MOB, slamCenter.x + Math.cos(angle) * getSlamRadius(),
                    slamCenter.y + 0.1D, slamCenter.z + Math.sin(angle) * getSlamRadius(), 0, 0.08D, 0.55D, 1.0D, 1.0D);
        }
    }

    private void warnBreath() {
        if (!(world instanceof WorldServer)) return;
        Vec3d start = getMouthOrigin();
        Vec3d direction = getBreathDirection();
        Vec3d end = getBreathEnd();
        int steps = Math.max(1, MathHelper.ceil(start.distanceTo(end)));
        for (int i = 0; i <= steps; i++) {
            Vec3d point = start.add(direction.scale(start.distanceTo(end) * i / steps));
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_MOB, point.x, point.y, point.z,
                    0, 0.06D, 0.45D, 0.95D, 1.0D);
        }
    }

    private void slamImpact() {
        if (slamCenter == null) return;
        playSound(SoundEvents.ENTITY_IRONGOLEM_ATTACK, 1.6F, 0.45F);
        playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.4F, 0.55F);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, slamCenter.x, slamCenter.y + 0.2D,
                    slamCenter.z, 6, 1.5D, 0.1D, 1.5D, 0.0D);
        }
        float radius = getSlamRadius();
        AxisAlignedBB box = new AxisAlignedBB(slamCenter.x - radius, slamCenter.y - getMawScale(), slamCenter.z - radius,
                slamCenter.x + radius, slamCenter.y + 3.0D * getMawScale(), slamCenter.z + radius);
        for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            double dx = victim.posX - slamCenter.x, dz = victim.posZ - slamCenter.z;
            if (!validTarget(victim) || dx * dx + dz * dz > radius * radius
                    || Math.abs(victim.posY - slamCenter.y) > 2.5D * getMawScale() || !clearTo(victim)) continue;
            if (victim.attackEntityFrom(DamageSource.causeMobDamage(this), getSlamDamage())) {
                Potion stun = Potion.REGISTRY.getObject(GIANT_STUN);
                // GCT-Core's hill giant uses the same registered 60-tick
                // immobilization. Standalone installations retain a movement lock.
                victim.addPotionEffect(new PotionEffect(stun == null ? PotionStop.potion : stun, STUN_TICKS, 0, false, true));
            }
        }
    }

    private void finishAction(int action) {
        if (action == MELEE) { meleeCooldown = 12; meleeSinceSlam++; }
        if (action == SLAM) { slamCooldown = 140; meleeSinceSlam = 0; }
        if (action == VOLLEY) { volleyCooldown = 180; preferVolley = false; }
        if (action == BREATH) { breathCooldown = 160; preferVolley = true; }
        cancelAction();
    }

    private void cancelAction() {
        dataManager.set(ACTION, IDLE);
        dataManager.set(ACTION_TICKS, 0);
        actionTarget = null;
        volleyTarget = castPosition = slamCenter = null;
        recoveryCooldown = 20;
        rotationPitch = 0.0F;
        navigator.clearPath();
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        cancelAction();
        meleeCooldown = 20;
        slamCooldown = 40;
        volleyCooldown = 40;
        breathCooldown = 40;
    }

    @Override
    public void onDeath(DamageSource source) {
        if (!world.isRemote) cancelAction();
        super.onDeath(source);
    }

    @Override @Nullable protected ResourceLocation getLootTable() { return LOOT_TABLE; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_POLAR_BEAR_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_POLAR_BEAR_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_POLAR_BEAR_DEATH; }
    @Override protected float getSoundPitch() { return super.getSoundPitch() * 0.55F; }

    private final class MawAttackAI extends EntityAIBase {
        private int pathDelay;
        MawAttackAI() { setMutexBits(3); }
        @Override public boolean shouldExecute() { return getAction() != IDLE || validTarget(getAttackTarget()); }
        @Override public boolean shouldContinueExecuting() { return shouldExecute(); }
        @Override public void resetTask() { navigator.clearPath(); pathDelay = 0; }

        @Override
        public void updateTask() {
            if (getAction() != IDLE) { stopForAction(); faceLocked(); return; }
            EntityLivingBase target = getAttackTarget();
            if (!validTarget(target)) return;
            getLookHelper().setLookPositionWithEntity(target, 25.0F, 25.0F);
            double distance = getDistanceSq(target);
            if (recoveryCooldown == 0 && getEntitySenses().canSee(target)) {
                if (trySpecialAction(target, distance)) return;
                double meleeReach = getMeleeReach();
                double slamReach = getSlamRadius() + 2.0D * getMawScale();
                if (onGround && distance <= slamReach * slamReach && Math.abs(target.posY - posY) <= 2.5D * getMawScale()
                        && slamCooldown == 0 && (distance > meleeReach * meleeReach || meleeSinceSlam >= 2)) {
                    if (beginAction(SLAM, target)) return;
                }
                if (distance <= meleeReach * meleeReach && Math.abs(target.posY - posY) <= 3.0D * getMawScale() && meleeCooldown == 0) {
                    if (beginAction(MELEE, target)) return;
                }
                if (distance >= 8.0D * 8.0D && distance <= getBreathRange() * getBreathRange()) {
                    if (volleyCooldown == 0 && (preferVolley || breathCooldown > 0)) {
                        if (beginAction(VOLLEY, target)) return;
                    }
                    if (breathCooldown == 0 && beginAction(BREATH, target)) return;
                    if (volleyCooldown == 0 && beginAction(VOLLEY, target)) return;
                }
            }
            // Skills cooling down never stop pursuit; tall creatures must keep
            // trying a path rather than waiting at the edge of casting range.
            if (--pathDelay <= 0) {
                pathDelay = 10;
                navigator.tryMoveToEntityLiving(target, 1.15D);
            }
        }
    }
}
