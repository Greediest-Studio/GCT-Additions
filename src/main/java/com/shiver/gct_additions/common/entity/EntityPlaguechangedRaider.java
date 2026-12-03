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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A human-sized aberration that commits to a visible destination before rushing. */
public final class EntityPlaguechangedRaider extends EntityMob {
    public static final int CHARGE_TICKS = 40;
    public static final int DASH_ANIMATION_TICKS = 50;
    public static final int MELEE_ANIMATION_TICKS = 12;
    public static final int MELEE_IMPACT_ELAPSED = 6;
    private static final int DASH_COOLDOWN_TICKS = 100;
    private static final int MELEE_COOLDOWN_TICKS = 20;
    private static final double MIN_DASH_RANGE = 6.0D;
    private static final double MAX_DASH_RANGE = 16.0D;
    private static final double MELEE_RANGE = 2.0D;
    private static final double DASH_HIT_RADIUS = 1.35D;
    private static final DataParameter<Integer> DASH_TICKS =
            EntityDataManager.createKey(EntityPlaguechangedRaider.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> MELEE_TICKS =
            EntityDataManager.createKey(EntityPlaguechangedRaider.class, DataSerializers.VARINT);
    private static final ResourceLocation LOOT_TABLE =
            new ResourceLocation(Tags.MOD_ID, "entities/plaguechanged_raider");
    private int dashCooldown;
    private int meleeCooldown;
    private double dashX;
    private double dashY;
    private double dashZ;
    private double strikeX;
    private double strikeY;
    private double strikeZ;
    private float dashYaw;
    @Nullable private EntityLivingBase dashTarget;
    @Nullable private EntityLivingBase meleeTarget;

    public EntityPlaguechangedRaider(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        experienceValue = 5;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(DASH_TICKS, 0);
        dataManager.register(MELEE_TICKS, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(32.0D);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(4.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24.0D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(5.0D);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new RaiderAttackAI());
        tasks.addTask(5, new EntityAIWanderAvoidWater(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class,
                10, true, false, SanityEvents::canSanityTargetPlayer));
    }

    public int getDashTicks() { return dataManager.get(DASH_TICKS); }

    public int getMeleeTicks() { return dataManager.get(MELEE_TICKS); }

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
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch,
            int increments, boolean teleport) {
        // Vanilla interpolates both relative movement and teleport packets over
        // three ticks. A charged dash must arrive with its impact animation.
        if (getDashTicks() > 0 && getDistanceSq(x, y, z) > 4.0D) {
            super.setPositionAndRotationDirect(x, y, z, yaw, pitch, 0, teleport);
            setPositionAndRotation(x, y, z, yaw, pitch);
            lastTickPosX = prevPosX = posX;
            lastTickPosY = prevPosY = posY;
            lastTickPosZ = prevPosZ = posZ;
            motionX = motionY = motionZ = 0.0D;
        } else {
            super.setPositionAndRotationDirect(x, y, z, yaw, pitch, increments, teleport);
        }
    }

    @Override
    public float getEyeHeight() { return 1.5F; }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        // Damage is applied at the slash's impact keyframe, never by another melee AI.
        return false;
    }

    @Override
    public void onLivingUpdate() {
        if (!world.isRemote) updateCombat();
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

    private void beginMelee(EntityLivingBase target) {
        meleeTarget = target;
        meleeCooldown = MELEE_COOLDOWN_TICKS;
        dataManager.set(MELEE_TICKS, MELEE_ANIMATION_TICKS);
        navigator.clearPath();
        playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.55F, 0.8F);
    }

    private boolean beginDash(EntityLivingBase target) {
        double dx = target.posX - posX;
        double dz = target.posZ - posZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < MIN_DASH_RANGE || distance > MAX_DASH_RANGE
                || Math.abs(target.posY - posY) > 2.0D) return false;
        dx /= distance;
        dz /= distance;
        // Stop in front of the target's original position rather than inside its body.
        double standOff = Math.max(1.0D, (width + target.width) * 0.5D + 0.2D);
        double x = target.posX - dx * standOff;
        double y = target.getEntityBoundingBox().minY;
        double z = target.posZ - dz * standOff;
        if (!canDashTo(x, y, z)) return false;
        dashX = x;
        dashY = y;
        dashZ = z;
        strikeX = target.posX;
        strikeY = target.posY;
        strikeZ = target.posZ;
        dashYaw = (float) (MathHelper.atan2(-dx, dz) * 180.0D / Math.PI);
        dashTarget = target;
        dashCooldown = DASH_COOLDOWN_TICKS;
        dataManager.set(DASH_TICKS, DASH_ANIMATION_TICKS);
        navigator.clearPath();
        faceDash();
        telegraph();
        playSound(SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK, 0.55F, 1.2F);
        return true;
    }

    private void updateCombat() {
        if (dashCooldown > 0) dashCooldown--;
        if (meleeCooldown > 0) meleeCooldown--;
        if (!isEntityAlive() || isAIDisabled()) {
            cancelActions();
            return;
        }
        int dash = getDashTicks();
        if (dash > 0) {
            if (dash > DASH_ANIMATION_TICKS - CHARGE_TICKS && !validTarget(dashTarget)) {
                cancelActions();
                return;
            }
            stopForAction();
            faceDash();
            dash--;
            dataManager.set(DASH_TICKS, dash);
            int elapsed = DASH_ANIMATION_TICKS - dash;
            if (elapsed < CHARGE_TICKS && elapsed % 5 == 0) telegraph();
            if (elapsed == CHARGE_TICKS) {
                if (onGround && !isRiding() && !isBeingRidden() && canDashTo(dashX, dashY, dashZ)) {
                    performDash();
                } else {
                    cancelActions();
                    meleeCooldown = MELEE_COOLDOWN_TICKS;
                }
            }
            if (dash == 0) dashTarget = null;
            return;
        }
        int melee = getMeleeTicks();
        if (melee > 0) {
            stopForAction();
            melee--;
            dataManager.set(MELEE_TICKS, melee);
            if (MELEE_ANIMATION_TICKS - melee == MELEE_IMPACT_ELAPSED
                    && validTarget(meleeTarget) && getDistanceSq(meleeTarget) <= MELEE_RANGE * MELEE_RANGE
                    && Math.abs(meleeTarget.posY - posY) <= 1.5D && hasClearStrike(meleeTarget)) {
                super.attackEntityAsMob(meleeTarget);
            }
            if (melee == 0) meleeTarget = null;
        }
    }

    private void cancelActions() {
        dataManager.set(DASH_TICKS, 0);
        dataManager.set(MELEE_TICKS, 0);
        dashTarget = null;
        meleeTarget = null;
    }

    private void stopForAction() {
        navigator.clearPath();
        moveForward = 0.0F;
        moveStrafing = 0.0F;
        motionX *= 0.3D;
        motionZ *= 0.3D;
    }

    private void faceDash() {
        rotationYaw = dashYaw;
        renderYawOffset = dashYaw;
        rotationYawHead = dashYaw;
        getLookHelper().setLookPosition(strikeX, strikeY + 1.0D, strikeZ, 180.0F, 180.0F);
    }

    private AxisAlignedBB boxAt(double x, double y, double z) {
        return getEntityBoundingBox().offset(x - posX, y - posY, z - posZ);
    }

    private boolean canDashTo(double x, double y, double z) {
        if (world.isRemote || y < 1.0D || y + height >= world.getHeight()) return false;
        Vec3d start = getPositionVector();
        Vec3d finish = new Vec3d(x, y, z);
        double distance = start.distanceTo(finish);
        if (distance > MAX_DASH_RANGE + 1.0D || Math.abs(y - posY) > 2.0D) return false;
        AxisAlignedBB landing = boxAt(x, y, z);
        AxisAlignedBB route = getEntityBoundingBox().union(landing).grow(1.0D);
        // All subsequent collision and fluid queries stay inside this loaded region.
        if (!world.isAreaLoaded(new BlockPos(route.minX, route.minY, route.minZ),
                new BlockPos(route.maxX, route.maxY, route.maxZ))
                || !world.getWorldBorder().contains(landing)
                || !world.getCollisionBoxes(this, landing).isEmpty()
                || world.containsAnyLiquid(landing.expand(0.0D, -0.08D, 0.0D))
                || !world.checkNoEntityCollision(landing, this)
                || world.getCollisionBoxes(this, landing.offset(0.0D, -0.08D, 0.0D)).isEmpty()) return false;
        Vec3d eyeOffset = new Vec3d(0.0D, height * 0.6D, 0.0D);
        if (world.rayTraceBlocks(start.add(eyeOffset), finish.add(eyeOffset), false, true, false) != null) return false;
        int steps = Math.max(1, MathHelper.ceil(distance * 4.0D));
        for (int step = 1; step <= steps; step++) {
            double fraction = step / (double) steps;
            AxisAlignedBB swept = boxAt(posX + (x - posX) * fraction,
                    posY + (y - posY) * fraction, posZ + (z - posZ) * fraction);
            // At quarter-block spacing these human-width boxes overlap: a thin wall
            // cannot be skipped between two samples, even when the chest ray is clear.
            if (!world.getCollisionBoxes(this, swept).isEmpty() || world.containsAnyLiquid(swept)) return false;
        }
        return true;
    }

    private void performDash() {
        Vec3d from = getPositionVector();
        setPositionAndUpdate(dashX, dashY, dashZ);
        motionX = motionY = motionZ = 0.0D;
        fallDistance = 0.0F;
        dashCooldown = DASH_COOLDOWN_TICKS;
        meleeCooldown = MELEE_COOLDOWN_TICKS;
        playSound(SoundEvents.ENTITY_ENDERMEN_TELEPORT, 0.65F, 1.5F);
        if (world instanceof WorldServer) {
            WorldServer server = (WorldServer) world;
            int points = Math.min(32, MathHelper.ceil(from.distanceTo(getPositionVector()) * 2.0D));
            for (int i = 0; i <= points; i++) {
                double t = i / (double) Math.max(1, points);
                server.spawnParticle(EnumParticleTypes.SPELL_MOB,
                        from.x + (dashX - from.x) * t, from.y + 0.9D + (dashY - from.y) * t,
                        from.z + (dashZ - from.z) * t, 0, 0.08D, 0.5D, 1.0D, 1.0D);
            }
            server.spawnParticle(EnumParticleTypes.SWEEP_ATTACK, strikeX, strikeY + 0.9D, strikeZ,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        AxisAlignedBB strike = new AxisAlignedBB(strikeX - DASH_HIT_RADIUS, strikeY - 0.5D,
                strikeZ - DASH_HIT_RADIUS, strikeX + DASH_HIT_RADIUS, strikeY + 2.0D, strikeZ + DASH_HIT_RADIUS);
        for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, strike)) {
            if (victim == this || victim instanceof EntityPlaguechangedRaider || !validTarget(victim)) continue;
            double dx = victim.posX - strikeX, dz = victim.posZ - strikeZ;
            if (dx * dx + dz * dz > DASH_HIT_RADIUS * DASH_HIT_RADIUS
                    || Math.abs(victim.posY - strikeY) > 1.5D || !hasClearStrike(victim)) continue;
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() + 3.0F;
            if (victim.attackEntityFrom(DamageSource.causeMobDamage(this), damage)) {
                applyEnchantments(this, victim);
                victim.knockBack(this, 0.45F, posX - victim.posX, posZ - victim.posZ);
                victim.velocityChanged = true;
            }
        }
        dashTarget = null;
    }

    private boolean hasClearStrike(EntityLivingBase victim) {
        Vec3d origin = getPositionVector().add(0.0D, height * 0.6D, 0.0D);
        Vec3d target = victim.getPositionVector().add(0.0D, Math.min(1.0D, victim.height * 0.5D), 0.0D);
        AxisAlignedBB sight = new AxisAlignedBB(origin, target);
        if (!world.isAreaLoaded(new BlockPos(sight.minX, sight.minY, sight.minZ),
                new BlockPos(sight.maxX, sight.maxY, sight.maxZ))) return false;
        return world.rayTraceBlocks(origin, target, false, true, false) == null;
    }

    private void telegraph() {
        if (!(world instanceof WorldServer)) return;
        WorldServer server = (WorldServer) world;
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6.0D;
            server.spawnParticle(EnumParticleTypes.SPELL_MOB, strikeX + Math.cos(angle) * DASH_HIT_RADIUS,
                    strikeY + 0.08D, strikeZ + Math.sin(angle) * DASH_HIT_RADIUS,
                    0, 0.14D, 0.5D, 1.0D, 1.0D);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        // Attack targets and warnings are transient, so chunk reload cancels them.
        cancelActions();
        dashCooldown = DASH_COOLDOWN_TICKS;
        meleeCooldown = MELEE_COOLDOWN_TICKS;
    }

    @Override @Nullable
    protected ResourceLocation getLootTable() { return LOOT_TABLE; }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_HUSK_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_HUSK_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_HUSK_DEATH; }

    @Override
    protected float getSoundPitch() { return super.getSoundPitch() * 0.85F; }

    private final class RaiderAttackAI extends EntityAIBase {
        private int pathDelay;

        RaiderAttackAI() { setMutexBits(3); }

        @Override
        public boolean shouldExecute() {
            return getDashTicks() > 0 || getMeleeTicks() > 0 || validTarget(getAttackTarget());
        }

        @Override
        public boolean shouldContinueExecuting() { return shouldExecute(); }

        @Override
        public void resetTask() {
            navigator.clearPath();
            pathDelay = 0;
        }

        @Override
        public void updateTask() {
            if (getDashTicks() > 0) {
                navigator.clearPath();
                faceDash();
                return;
            }
            if (getMeleeTicks() > 0) {
                navigator.clearPath();
                return;
            }
            EntityLivingBase target = getAttackTarget();
            if (!validTarget(target)) return;
            getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            double distance = getDistanceSq(target);
            if (meleeCooldown == 0 && distance <= MELEE_RANGE * MELEE_RANGE
                    && Math.abs(target.posY - posY) <= 1.5D && hasClearStrike(target)) {
                beginMelee(target);
            } else if (dashCooldown == 0 && onGround && !isRiding() && !isBeingRidden()
                    && distance >= MIN_DASH_RANGE * MIN_DASH_RANGE && distance <= MAX_DASH_RANGE * MAX_DASH_RANGE
                    && getEntitySenses().canSee(target)) {
                if (!beginDash(target)) dashCooldown = 10;
            } else if (--pathDelay <= 0) {
                pathDelay = 10;
                navigator.tryMoveToEntityLiving(target, 1.1D);
            }
        }
    }
}
