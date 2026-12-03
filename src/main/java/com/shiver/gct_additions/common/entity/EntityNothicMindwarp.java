package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.events.SanityEvents;
import com.shiver.gct_additions.common.potions.PotionBluefire;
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
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** A crouched aberration whose telegraphed, committed slam can be sidestepped. */
public final class EntityNothicMindwarp extends EntityMob {
    public static final int ATTACK_ANIMATION_TICKS = 40;
    public static final int SLAM_IMPACT_ELAPSED = 28;
    private static final int RECOVERY_COOLDOWN_TICKS = 20;
    private static final double SLAM_REACH = 1.5D;
    private static final double SLAM_RADIUS = 2.5D;
    private static final DataParameter<Integer> ATTACK_TICKS =
            EntityDataManager.createKey(EntityNothicMindwarp.class, DataSerializers.VARINT);
    private static final ResourceLocation LOOT_TABLE =
            new ResourceLocation(Tags.MOD_ID, "entities/nothic_mindwarp");
    private int attackCooldown;
    private double slamX;
    private double slamY;
    private double slamZ;
    private float slamYaw;

    public EntityNothicMindwarp(World world) {
        super(world);
        setSize(1.4F, 2.15F);
        experienceValue = 10;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(ATTACK_TICKS, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(60.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.27D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(8.0D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24.0D);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5D);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new SlamAttackAI());
        tasks.addTask(5, new EntityAIWanderAvoidWater(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class,
                10, true, false, SanityEvents::canSanityTargetPlayer));
    }

    public int getAttackTicks() {
        return dataManager.get(ATTACK_TICKS);
    }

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
    public float getEyeHeight() {
        return 1.5625F;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        // All melee damage belongs to the impact frame, never to the chase AI.
        return false;
    }

    @Override
    public void onLivingUpdate() {
        if (!world.isRemote) {
            updateSlam();
        }
        super.onLivingUpdate();
    }

    private boolean validTarget(@Nullable EntityLivingBase target) {
        if (target == null || !target.isEntityAlive() || isOnSameTeam(target)) return false;
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            return !player.isSpectator() && !player.capabilities.isCreativeMode
                    && SanityEvents.canSanityTargetPlayer(player);
        }
        return true;
    }

    private void beginSlam(EntityLivingBase target) {
        double dx = target.posX - posX;
        double dz = target.posZ - posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.001D) {
            dx = -MathHelper.sin(rotationYaw * (float) Math.PI / 180.0F);
            dz = MathHelper.cos(rotationYaw * (float) Math.PI / 180.0F);
        } else {
            dx /= length;
            dz /= length;
        }
        slamX = posX + dx * SLAM_REACH;
        slamY = posY;
        slamZ = posZ + dz * SLAM_REACH;
        slamYaw = (float) (MathHelper.atan2(-dx, dz) * 180.0D / Math.PI);
        dataManager.set(ATTACK_TICKS, ATTACK_ANIMATION_TICKS);
        navigator.clearPath();
        faceSlam();
        playSound(SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK, 0.65F, 0.65F);
        telegraph();
    }

    private void updateSlam() {
        if (attackCooldown > 0) attackCooldown--;
        int remaining = getAttackTicks();
        if (remaining == 0) return;
        if (!isEntityAlive() || isAIDisabled()) {
            dataManager.set(ATTACK_TICKS, 0);
            return;
        }
        navigator.clearPath();
        moveForward = 0.0F;
        moveStrafing = 0.0F;
        motionX *= 0.35D;
        motionZ *= 0.35D;
        faceSlam();
        remaining--;
        dataManager.set(ATTACK_TICKS, remaining);
        int elapsed = ATTACK_ANIMATION_TICKS - remaining;
        if (elapsed < SLAM_IMPACT_ELAPSED && elapsed % 4 == 0) telegraph();
        if (elapsed == SLAM_IMPACT_ELAPSED) impact();
        if (remaining == 0) attackCooldown = RECOVERY_COOLDOWN_TICKS;
    }

    private void faceSlam() {
        rotationYaw = slamYaw;
        renderYawOffset = slamYaw;
        rotationYawHead = slamYaw;
        getLookHelper().setLookPosition(slamX, slamY + 1.0D, slamZ, 180.0F, 180.0F);
    }

    private void telegraph() {
        if (!(world instanceof WorldServer)) return;
        WorldServer server = (WorldServer) world;
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8.0D;
            server.spawnParticle(EnumParticleTypes.SPELL_MOB,
                    slamX + Math.cos(angle) * SLAM_RADIUS, slamY + 0.12D,
                    slamZ + Math.sin(angle) * SLAM_RADIUS,
                    0, 0.12D, 0.45D, 1.0D, 1.0D);
        }
    }

    private void impact() {
        playSound(SoundEvents.ENTITY_IRONGOLEM_ATTACK, 1.0F, 0.65F);
        playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 0.65F, 1.35F);
        if (world instanceof WorldServer) {
            WorldServer server = (WorldServer) world;
            server.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, slamX, slamY + 0.35D, slamZ,
                    3, 0.6D, 0.1D, 0.6D, 0.0D);
            for (int ring = 1; ring <= 3; ring++) {
                for (int i = 0; i < 16; i++) {
                    double angle = i * Math.PI / 8.0D;
                    server.spawnParticle(EnumParticleTypes.SPELL_MOB,
                            slamX + Math.cos(angle) * SLAM_RADIUS * ring / 3.0D, slamY + 0.2D,
                            slamZ + Math.sin(angle) * SLAM_RADIUS * ring / 3.0D,
                            0, 0.08D, 0.6D, 1.0D, 1.0D);
                }
            }
        }
        AxisAlignedBB area = new AxisAlignedBB(slamX - SLAM_RADIUS, slamY - 1.0D, slamZ - SLAM_RADIUS,
                slamX + SLAM_RADIUS, slamY + 2.5D, slamZ + SLAM_RADIUS);
        for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (victim == this || victim instanceof EntityNothicMindwarp || !validTarget(victim)) continue;
            double dx = victim.posX - slamX;
            double dz = victim.posZ - slamZ;
            if (dx * dx + dz * dz > SLAM_RADIUS * SLAM_RADIUS || Math.abs(victim.posY - slamY) > 2.0D) continue;
            Vec3d from = new Vec3d(posX, posY + 1.0D, posZ);
            Vec3d to = victim.getPositionVector().add(0.0D, Math.min(1.0D, victim.height * 0.5D), 0.0D);
            if (world.rayTraceBlocks(from, to, false, true, false) != null) continue;
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
            if (victim.attackEntityFrom(DamageSource.causeMobDamage(this), damage)) {
                victim.addPotionEffect(new PotionEffect(PotionBluefire.potion, 60, 0, false, false));
                victim.knockBack(this, 0.65F, posX - victim.posX, posZ - victim.posZ);
                victim.motionY = Math.max(victim.motionY, 0.3D);
                victim.velocityChanged = true;
            }
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        // A reloaded creature never resumes an attack without its original warning.
        dataManager.set(ATTACK_TICKS, 0);
        attackCooldown = RECOVERY_COOLDOWN_TICKS;
    }

    @Override @Nullable
    protected ResourceLocation getLootTable() {
        return LOOT_TABLE;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_ENDERMEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ENDERMEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ENDERMEN_DEATH;
    }

    @Override
    protected float getSoundPitch() {
        return super.getSoundPitch() * 0.7F;
    }

    private final class SlamAttackAI extends EntityAIBase {
        private int pathDelay;

        SlamAttackAI() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return getAttackTicks() > 0 || validTarget(getAttackTarget());
        }

        @Override
        public boolean shouldContinueExecuting() {
            return shouldExecute();
        }

        @Override
        public void resetTask() {
            navigator.clearPath();
            pathDelay = 0;
        }

        @Override
        public void updateTask() {
            if (getAttackTicks() > 0) {
                navigator.clearPath();
                faceSlam();
                return;
            }
            EntityLivingBase target = getAttackTarget();
            if (!validTarget(target)) return;
            getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            if (attackCooldown == 0 && onGround && getDistanceSq(target) <= 3.5D * 3.5D
                    && Math.abs(target.posY - posY) <= 2.0D && getEntitySenses().canSee(target)) {
                beginSlam(target);
            } else if (--pathDelay <= 0) {
                pathDelay = 10;
                navigator.tryMoveToEntityLiving(target, 1.1D);
            }
        }
    }
}
