package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.events.SanityEvents;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackRanged;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** An uninfected, floating aberration whose central eye releases psychic rays. */
public final class EntityBeholder extends EntityMob implements IRangedAttackMob {
    public static final float MODEL_SCALE = 0.44F;
    public static final float BEAM_RANGE = 16.0F;
    public static final int BEAM_INTERVAL = 40;
    public static final int MIND_BEAM_ANIMATION_TICKS = 8;
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/beholder");
    private static final DataParameter<Integer> MIND_BEAM_TICKS = EntityDataManager.createKey(EntityBeholder.class, DataSerializers.VARINT);
    private static final DataParameter<Float> MIND_BEAM_X = EntityDataManager.createKey(EntityBeholder.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> MIND_BEAM_Y = EntityDataManager.createKey(EntityBeholder.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> MIND_BEAM_Z = EntityDataManager.createKey(EntityBeholder.class, DataSerializers.FLOAT);
    private int beamCooldown;

    public EntityBeholder(World world) {
        super(world);
        setSize(1.0F, 1.0F);
        experienceValue = 5;
        moveHelper = new EntityFlyHelper(this);
        setNoGravity(true);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(MIND_BEAM_TICKS, 0);
        dataManager.register(MIND_BEAM_X, 0.0F);
        dataManager.register(MIND_BEAM_Y, 0.0F);
        dataManager.register(MIND_BEAM_Z, 0.0F);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        PathNavigateFlying navigator = new PathNavigateFlying(this, world);
        navigator.setCanOpenDoors(false);
        navigator.setCanEnterDoors(true);
        navigator.setCanFloat(true);
        return navigator;
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(1, new EntityAIAttackRanged(this, 1.5D, BEAM_INTERVAL, BEAM_RANGE));
        tasks.addTask(3, new EntityAIWander(this, 1.0D, 50));
        tasks.addTask(4, new EntityAILookIdle(this));
        targetTasks.addTask(2, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(5, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class,
                10, false, false, SanityEvents::canSanityTargetPlayer));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0);
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.4D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.45D);
    }

    @Override public void setNoGravity(boolean ignored) { super.setNoGravity(true); }
    @Override public float getEyeHeight() { return 30.0F * MODEL_SCALE / 16.0F; }
    @Override public boolean attackEntityAsMob(Entity target) { return false; }
    @Override public void setSwingingArms(boolean swinging) {}
    @Override public void fall(float distance, float multiplier) { fallDistance = 0; }
    @Override protected void updateFallState(double y, boolean grounded, IBlockState state, BlockPos pos) { fallDistance = 0; }
    @Override public boolean isOnLadder() { return false; }

    @Override
    public void onUpdate() {
        if (!world.isRemote) {
            if (beamCooldown > 0) beamCooldown--;
            if (getMindBeamTicks() > 0) dataManager.set(MIND_BEAM_TICKS, getMindBeamTicks() - 1);
        }
        super.onUpdate();
    }

    @Override
    public void onLivingUpdate() {
        if (PlaguechangedConversion.update(this)) return;
        super.onLivingUpdate();
    }

    /** Flying movement keeps vertical input and does not inherit ground friction or gravity. */
    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (isServerWorld() || canPassengerSteer()) {
            float acceleration = isInWater() || isInLava() ? 0.02F : 0.08F;
            moveRelative(strafe, vertical, forward, acceleration);
            move(MoverType.SELF, motionX, motionY, motionZ);
            double drag = isInWater() ? 0.8D : isInLava() ? 0.5D : 0.91D;
            motionX *= drag;
            motionY *= drag;
            motionZ *= drag;
            fallDistance = 0;
        }
        prevLimbSwingAmount = limbSwingAmount;
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        float movement = Math.min(1, MathHelper.sqrt(dx * dx + dz * dz) * 4);
        limbSwingAmount += (movement - limbSwingAmount) * 0.4F;
        limbSwing += limbSwingAmount;
    }

    public int getMindBeamTicks() { return dataManager.get(MIND_BEAM_TICKS); }

    /** The synchronized endpoint is relative to this entity to retain precision far from spawn. */
    public Vec3d getMindBeamEnd() {
        return getPositionVector().add(dataManager.get(MIND_BEAM_X), dataManager.get(MIND_BEAM_Y), dataManager.get(MIND_BEAM_Z));
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        if (world.isRemote || !(world instanceof WorldServer) || beamCooldown > 0 || target == null || !target.isEntityAlive()
                || target == this || isOnSameTeam(target) || getDistanceSq(target) > BEAM_RANGE * BEAM_RANGE) return;
        Vec3d origin = getBeamOrigin();
        if (world.rayTraceBlocks(getPositionEyes(1), origin, false, true, false) != null) return;
        Vec3d aim = target.getPositionVector().add(0, target.height * 0.65D, 0);
        RayTraceResult obstruction = world.rayTraceBlocks(origin, aim, false, true, false);
        Vec3d end = obstruction == null ? aim : obstruction.hitVec;
        beamCooldown = BEAM_INTERVAL;
        Vec3d relative = end.subtract(getPositionVector());
        dataManager.set(MIND_BEAM_X, (float) relative.x);
        dataManager.set(MIND_BEAM_Y, (float) relative.y);
        dataManager.set(MIND_BEAM_Z, (float) relative.z);
        dataManager.set(MIND_BEAM_TICKS, MIND_BEAM_ANIMATION_TICKS);
        spawnMindBeam((WorldServer) world, origin, end);
        playSound(SoundEvents.EVOCATION_ILLAGER_CAST_SPELL, 0.65F, 1.35F);
        if (obstruction == null) {
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
            target.attackEntityFrom(new EntityDamageSource("beholder_mind_beam", this).setMagicDamage(), damage);
        }
    }

    /** Match the shared model's eye socket and hover animation exactly. */
    public Vec3d getBeamOrigin() {
        float radians = (float) Math.PI / 180;
        float yaw = renderYawOffset + MathHelper.clamp(rotationYawHead - renderYawOffset, -55, 55) * 0.65F;
        float pitch = MathHelper.clamp(rotationPitch, -35, 35) * 0.45F;
        float phase = (ticksExisted / 20.0F + (getEntityId() & 15) / 8.0F) % 4;
        float hover = 1.5F * (1 - Math.abs(phase - 1));
        if (phase > 2) hover = -1.5F * (1 - Math.abs(phase - 3));
        return new Vec3d(0, 4, 15).rotatePitch(-pitch * radians)
                .add(0, 26 + hover, 0).rotateYaw(-yaw * radians)
                .scale(MODEL_SCALE / 16.0D).add(getPositionVector());
    }

    private static void spawnMindBeam(WorldServer world, Vec3d source, Vec3d end) {
        int count = Math.max(1, MathHelper.ceil(source.distanceTo(end) * 4));
        Vec3d step = end.subtract(source).scale(1.0D / count);
        for (int i = 0; i <= count; i++) {
            Vec3d point = source.add(step.scale(i));
            world.spawnParticle(EnumParticleTypes.SPELL_MOB, point.x, point.y, point.z, 0, 0.72D, 0.22D, 0.85D, 1);
            if (i % 4 == 0) world.spawnParticle(EnumParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override @Nullable protected ResourceLocation getLootTable() { return LOOT_TABLE; }
    @Override @Nullable protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_SQUID_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SQUID_DEATH; }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("MindBeamCooldown", beamCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        beamCooldown = MathHelper.clamp(tag.getInteger("MindBeamCooldown"), 0, BEAM_INTERVAL);
    }
}
