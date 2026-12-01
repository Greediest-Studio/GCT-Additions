package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

public abstract class EntityElementalBlaze extends EntityMob {
    private static final double MELEE_DAMAGE = 6.0D;
    private static final double MOVEMENT_SPEED = 0.23D;
    private static final double FOLLOW_RANGE = 48.0D;
    private static final DataParameter<Boolean> CHARGED =
            EntityDataManager.createKey(EntityElementalBlaze.class, DataSerializers.BOOLEAN);

    private final ResourceLocation lootTable;
    private final EnumParticleTypes elementParticle;
    private final ResourceLocation ambientSound;
    private final ResourceLocation hurtSound;
    private final ResourceLocation deathSound;
    private float heightOffset = 0.5F;
    private int heightOffsetUpdateTime;

    protected EntityElementalBlaze(World world, String element, EnumParticleTypes elementParticle, boolean fireImmune) {
        super(world);
        this.lootTable = new ResourceLocation(Tags.MOD_ID, "entities/" + element);
        this.elementParticle = elementParticle;
        this.ambientSound = new ResourceLocation(Tags.MOD_ID, element + "_br");
        this.hurtSound = new ResourceLocation(Tags.MOD_ID, element + "_ht");
        this.deathSound = new ResourceLocation(Tags.MOD_ID, element + "_de");
        this.experienceValue = 10;
        this.isImmuneToFire = fireImmune;
        setPathPriority(PathNodeType.WATER, -1.0F);
        if (fireImmune) {
            setPathPriority(PathNodeType.LAVA, 8.0F);
            setPathPriority(PathNodeType.DANGER_FIRE, 0.0F);
            setPathPriority(PathNodeType.DAMAGE_FIRE, 0.0F);
        }
    }

    @Override
    protected ResourceLocation getLootTable() {
        return lootTable;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(CHARGED, false);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(4, new ElementalAttack(this));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0D));
        tasks.addTask(7, new EntityAIWanderAvoidWater(this, 1.0D, 0.0F));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(MELEE_DAMAGE);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(MOVEMENT_SPEED);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(FOLLOW_RANGE);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        NBTTagList attributes = compound.getTagList("Attributes", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < attributes.tagCount(); i++) {
            if (SharedMonsterAttributes.FLYING_SPEED.getName().equals(attributes.getCompoundTagAt(i).getString("Name"))) {
                // The previous flying AI always saved this attribute and enabled NoGravity.
                NBTTagCompound migrated = compound.copy();
                migrated.getTagList("Attributes", Constants.NBT.TAG_COMPOUND).removeTag(i);
                super.readEntityFromNBT(migrated);
                setNoGravity(false);
                migrateAttributeDefault(SharedMonsterAttributes.ATTACK_DAMAGE, 4.0D, MELEE_DAMAGE);
                migrateAttributeDefault(SharedMonsterAttributes.MOVEMENT_SPEED, 0.3D, MOVEMENT_SPEED);
                migrateAttributeDefault(SharedMonsterAttributes.FOLLOW_RANGE, 16.0D, FOLLOW_RANGE);
                return;
            }
        }
        super.readEntityFromNBT(compound);
    }

    private void migrateAttributeDefault(IAttribute attribute, double oldValue, double newValue) {
        IAttributeInstance instance = getEntityAttribute(attribute);
        if (instance.getBaseValue() == oldValue) {
            instance.setBaseValue(newValue);
        }
    }

    @Override
    public void onLivingUpdate() {
        if (!onGround && motionY < 0.0D) {
            motionY *= 0.6D;
        }

        if (world.isRemote) {
            for (int i = 0; i < 2; i++) {
                world.spawnParticle(elementParticle, posX + (rand.nextDouble() - 0.5D) * width,
                        posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - 0.5D) * width,
                        0.0D, 0.0D, 0.0D);
            }
            if (dataManager.get(CHARGED)) {
                for (int i = 0; i < 3; i++) {
                    world.spawnParticle(elementParticle, posX + (rand.nextDouble() - 0.5D) * 1.3D,
                            posY + getEyeHeight() + (rand.nextDouble() - 0.5D) * 0.6D,
                            posZ + (rand.nextDouble() - 0.5D) * 1.3D, 0.0D, 0.04D, 0.0D);
                }
            }
        }
        super.onLivingUpdate();
    }

    @Override
    protected void updateAITasks() {
        if (isWet()) {
            attackEntityFrom(DamageSource.DROWN, 1.0F);
        }
        if (--heightOffsetUpdateTime <= 0) {
            heightOffsetUpdateTime = 100;
            heightOffset = 0.5F + (float) rand.nextGaussian() * 3.0F;
        }

        EntityLivingBase target = getAttackTarget();
        if (target != null && target.posY + target.getEyeHeight() > posY + getEyeHeight() + heightOffset) {
            motionY += (0.3D - motionY) * 0.3D;
            isAirBorne = true;
        }
        super.updateAITasks();
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvent.REGISTRY.getObject(ambientSound);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvent.REGISTRY.getObject(hurtSound);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvent.REGISTRY.getObject(deathSound);
    }

    protected abstract EntityElementalBolt createBolt();

    private void shootBolt(EntityLivingBase target, double distanceSq) {
        EntityElementalBolt bolt = createBolt();
        bolt.setPosition(posX, posY + height * 0.5D + 0.5D, posZ);
        float speed = 1.5F;
        double flightTicks = Math.sqrt(distanceSq) / speed;
        double targetY = target.getEntityBoundingBox().minY + target.height * 0.5D;
        double lift = EntityElementalBolt.GRAVITY * flightTicks * flightTicks * 0.5D;
        bolt.shoot(target.posX - posX, targetY - bolt.posY + lift, target.posZ - posZ, speed, 1.0F);
        world.playEvent(null, 1018, new BlockPos(this), 0);
        world.spawnEntity(bolt);
    }

    private static class ElementalAttack extends EntityAIBase {
        private final EntityElementalBlaze blaze;
        private int attackStep;
        private int attackTime;

        ElementalAttack(EntityElementalBlaze blaze) {
            this.blaze = blaze;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = blaze.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void startExecuting() {
            attackStep = 0;
        }

        @Override
        public void resetTask() {
            blaze.dataManager.set(CHARGED, false);
        }

        @Override
        public void updateTask() {
            --attackTime;
            EntityLivingBase target = blaze.getAttackTarget();
            double distanceSq = blaze.getDistanceSq(target);
            double followRange = blaze.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).getAttributeValue();

            if (distanceSq < 4.0D) {
                if (attackTime <= 0) {
                    attackTime = 20;
                    blaze.attackEntityAsMob(target);
                }
                blaze.getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1.0D);
            } else if (distanceSq < followRange * followRange) {
                if (attackTime <= 0) {
                    advanceVolley(target, distanceSq);
                }
                blaze.getLookHelper().setLookPositionWithEntity(target, 10.0F, 10.0F);
            } else {
                blaze.getNavigator().clearPath();
                blaze.getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1.0D);
            }
        }

        private void advanceVolley(EntityLivingBase target, double distanceSq) {
            ++attackStep;
            if (attackStep == 1) {
                attackTime = 60;
                blaze.dataManager.set(CHARGED, true);
            } else if (attackStep <= 4) {
                attackTime = 6;
                blaze.shootBolt(target, distanceSq);
            } else {
                attackTime = 100;
                attackStep = 0;
                blaze.dataManager.set(CHARGED, false);
            }
        }
    }
}
