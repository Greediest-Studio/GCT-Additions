package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.client.render.RenderZethur;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityZethur {
    private static final ResourceLocation ZEPHYR = new ResourceLocation("aether_legacy", "zephyr");
    private static final ResourceLocation ZEPHYR_CALL = new ResourceLocation("aether_legacy", "aemob.zephyr.call");
    private static final ResourceLocation ZEPHYR_SHOOT = new ResourceLocation("aether_legacy", "aemob.zephyr.shoot");

    private EntityZethur() {}

    @SideOnly(Side.CLIENT)
    public static void registerRenderers(FMLPreInitializationEvent event) {
        RenderingRegistry.registerEntityRenderingHandler(ZethurEntity.class, RenderZethur::new);
    }

    private enum Attack {
        BURST(70, 20, 28),
        THUNDER_BALL(71, 24, 36),
        LIGHTNING(72, 24, 44);

        final byte status;
        final int windup;
        final int cooldown;

        Attack(int status, int windup, int cooldown) {
            this.status = (byte) status;
            this.windup = windup;
            this.cooldown = cooldown;
        }
    }

    public static class ZethurEntity extends EntityMob {
        private static final Attack[] ATTACK_ORDER = {Attack.BURST, Attack.THUNDER_BALL, Attack.BURST, Attack.LIGHTNING};
        private static final byte END_CHARGE = 73;
        private static final byte RELEASE_ATTACK = 74;
        private static final int RECOIL_TICKS = 8;
        private static final double PROJECTILE_RANGE_SQ = 32.0D * 32.0D;
        private static final double STRIKE_HEIGHT = 12.0D;
        private static final double STRIKE_RADIUS = 2.0D;
        private static final double FLIGHT_SPEED = 0.72D;
        private static final double STEERING = 0.30D;
        private static final int OVERHEAD_TIMEOUT = 100;
        private static final float[] BURST_SPREAD = {-11.0F, -5.5F, 0.0F, 5.5F, 11.0F};

        private final BossInfoServer bossInfo;
        private int attackIndex;
        private int cooldown = 20;
        private int approachTicks;
        private int chargeTicks;
        private int releaseTicks;
        @Nullable
        private Attack chargingAttack;
        @Nullable
        private EntityLivingBase castTarget;
        @Nullable
        private Vec3d strikePoint;
        @Nullable
        private Vec3d flightGoal;

        public ZethurEntity(World world) {
            super(world);
            this.bossInfo = new BossInfoServer(getDisplayName(), BossInfo.Color.PURPLE, BossInfo.Overlay.PROGRESS);
            setSize(6.0F, 4.5F);
            setPosition(this.posX, this.posY, this.posZ);
            this.stepHeight = 0.0F;
            this.experienceValue = 1000;
            this.isImmuneToFire = true;
            setNoGravity(true);
            enablePersistence();
        }

        @Override
        protected void initEntityAI() {
            super.initEntityAI();
            this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
            this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, 0, false, false, null));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(48.0D);
            getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(10.0D);
            getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(19000.0D);
            getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(40.0D);
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {
            super.readEntityFromNBT(tag);
            IAttributeInstance followRange = getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);
            if (followRange.getBaseValue() == 16.0D) {
                followRange.setBaseValue(48.0D);
            }
            setNoGravity(true);
        }

        @Override
        protected void updateAITasks() {
            super.updateAITasks();
            if (!isEntityAlive()) {
                return;
            }
            EntityLivingBase target = getAttackTarget();
            if (this.cooldown > 0) {
                this.cooldown--;
            }
            if (this.chargeTicks > 0) {
                updateCharge();
            } else if (this.approachTicks > 0) {
                flyAboveTarget();
            } else if (canAttack(target)) {
                flyForRangedAttack(target);
            } else {
                flyIdle();
            }
        }

        private boolean canAttack(@Nullable EntityLivingBase target) {
            return target != null && target.world == this.world && target.isEntityAlive() && !isOnSameTeam(target)
                && (!(target instanceof EntityPlayer) || (!((EntityPlayer) target).capabilities.disableDamage
                    && !((EntityPlayer) target).isSpectator()));
        }

        private void flyForRangedAttack(EntityLivingBase target) {
            face(target.getPositionVector());
            double distanceSq = getDistanceSq(target);
            boolean visible = getEntitySenses().canSee(target);
            if (this.cooldown == 0 && distanceSq <= PROJECTILE_RANGE_SQ) {
                Attack attack = ATTACK_ORDER[this.attackIndex];
                if (visible || attack == Attack.LIGHTNING) {
                    this.attackIndex = (this.attackIndex + 1) % ATTACK_ORDER.length;
                    this.castTarget = target;
                    if (attack == Attack.LIGHTNING) {
                        this.approachTicks = OVERHEAD_TIMEOUT;
                        flyAboveTarget();
                    } else {
                        beginCharge(attack);
                    }
                    return;
                }
            }

            Vec3d offset = getPositionVector().subtract(target.getPositionVector());
            Vec3d horizontal = new Vec3d(offset.x, 0.0D, offset.z).normalize();
            if (horizontal.lengthSquared() == 0.0D) {
                horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
            }
            double side = ((this.ticksExisted / 60) & 1) == 0 ? 0.2D : -0.2D;
            Vec3d perch = target.getPositionVector().add(horizontal.rotateYaw((float) side).scale(visible ? 13.0D : 8.0D))
                .add(0.0D, visible ? 5.0D : 9.0D, 0.0D);
            steerTowards(perch, FLIGHT_SPEED);
        }

        private void flyAboveTarget() {
            if (!canAttack(this.castTarget) || --this.approachTicks == 0) {
                cancelAttack();
                return;
            }
            Vec3d targetFeet = this.castTarget.getPositionVector();
            Vec3d above = targetFeet.add(0.0D, STRIKE_HEIGHT, 0.0D);
            face(targetFeet);
            if (above.y + this.height >= this.world.getHeight()) {
                cancelAttack();
                return;
            }
            double dx = above.x - this.posX;
            double dz = above.z - this.posZ;
            if (dx * dx + dz * dz <= 2.25D && Math.abs(above.y - this.posY) <= 1.5D
                && trace(getPositionVector(), targetFeet.add(0.0D, 0.1D, 0.0D)) == null) {
                this.approachTicks = 0;
                this.strikePoint = targetFeet;
                this.flightGoal = above;
                beginCharge(Attack.LIGHTNING);
                showStrikeMarker();
                return;
            }
            steerTowards(above, 0.95D);
        }

        private void beginCharge(Attack attack) {
            this.chargingAttack = attack;
            this.chargeTicks = attack.windup;
            this.world.setEntityState(this, attack.status);
            playZephyrSound(ZEPHYR_CALL, SoundEvents.ENTITY_GHAST_WARN, 1.4F);
        }

        private void updateCharge() {
            Attack attack = this.chargingAttack;
            if (attack == Attack.LIGHTNING) {
                steerTowards(this.flightGoal, 0.4D);
                face(this.strikePoint);
                if (this.chargeTicks % 4 == 0) {
                    showStrikeMarker();
                }
            } else {
                if (!canAttack(this.castTarget) || getDistanceSq(this.castTarget) > PROJECTILE_RANGE_SQ) {
                    cancelAttack();
                    return;
                }
                face(this.castTarget.getPositionVector());
                slowDown();
            }
            if (--this.chargeTicks == 0) {
                if (attack == Attack.LIGHTNING) {
                    strikeAtLockedPoint();
                } else {
                    fireProjectiles(attack, this.castTarget);
                }
                this.world.setEntityState(this, RELEASE_ATTACK);
                this.cooldown = attack.cooldown;
                this.chargingAttack = null;
                this.strikePoint = null;
                this.castTarget = null;
                this.flightGoal = null;
            }
        }

        private void cancelAttack() {
            this.approachTicks = 0;
            this.chargeTicks = 0;
            this.chargingAttack = null;
            this.castTarget = null;
            this.strikePoint = null;
            this.flightGoal = null;
            this.cooldown = 16;
            this.world.setEntityState(this, END_CHARGE);
        }

        private void fireProjectiles(Attack attack, EntityLivingBase target) {
            if (!getEntitySenses().canSee(target)) {
                return;
            }
            Vec3d faceCenter = getPositionVector().add(0.0D, this.height * 0.36D, 0.0D);
            Vec3d aim = target.getPositionVector().add(0.0D, target.height * 0.55D, 0.0D);
            Vec3d direction = aim.subtract(faceCenter).normalize();
            Vec3d facing = new Vec3d(direction.x, 0.0D, direction.z).normalize();
            Vec3d muzzle = faceCenter.add(facing.scale(this.width / 2.0D + 0.4D));
            if (trace(faceCenter, muzzle) != null) {
                return;
            }
            if (attack == Attack.THUNDER_BALL) {
                Vec3d delta = target.getPositionVector().add(0.0D, 0.1D, 0.0D).subtract(muzzle);
                double ticks = MathHelper.clamp(Math.sqrt(delta.x * delta.x + delta.z * delta.z) / 1.05D, 6.0D, 24.0D);
                double vertical = MathHelper.clamp(delta.y / ticks + 0.5D * EntityZethurStormBall.THUNDER_BALL_GRAVITY * ticks,
                    -0.85D, 0.35D);
                Vec3d velocity = new Vec3d(delta.x / ticks, vertical, delta.z / ticks);
                shootBall(muzzle, velocity, (float) velocity.length(), true);
            } else {
                Vec3d spreadCenter = aim.subtract(muzzle).normalize();
                for (float spread : BURST_SPREAD) {
                    shootBall(muzzle, spreadCenter.rotateYaw((float) Math.toRadians(spread)), 1.25F, false);
                }
            }
            playZephyrSound(ZEPHYR_SHOOT, SoundEvents.ENTITY_GHAST_SHOOT, 1.6F);
        }

        private void shootBall(Vec3d origin, Vec3d direction, float speed, boolean explosive) {
            EntityZethurStormBall ball = new EntityZethurStormBall(this.world, this, explosive);
            ball.setPosition(origin.x, origin.y, origin.z);
            ball.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
            this.world.spawnEntity(ball);
        }

        private void showStrikeMarker() {
            if (!(this.world instanceof WorldServer)) {
                return;
            }
            WorldServer server = (WorldServer) this.world;
            for (int i = 0; i < 12; i++) {
                double angle = Math.PI * i / 6.0D;
                server.spawnParticle(EnumParticleTypes.SPELL_MOB, this.strikePoint.x + Math.cos(angle) * STRIKE_RADIUS,
                    this.strikePoint.y + 0.12D, this.strikePoint.z + Math.sin(angle) * STRIKE_RADIUS,
                    0, 0.48D, 0.67D, 1.0D, 1.0D);
            }
        }

        private void strikeAtLockedPoint() {
            if (!(this.world instanceof WorldServer)) {
                return;
            }
            Vec3d from = getPositionVector().add(0.0D, 0.2D, 0.0D);
            Vec3d to = this.strikePoint.add(0.0D, 0.12D, 0.0D);
            if (!this.world.isBlockLoaded(new BlockPos(to))) {
                return;
            }
            RayTraceResult hit = trace(from, to);
            drawLightning((WorldServer) this.world, from, hit == null ? to : hit.hitVec);
            this.world.playSound(null, to.x, to.y, to.z, SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.WEATHER, 2.0F, 1.0F);
            if (hit != null) {
                return;
            }
            AxisAlignedBB area = new AxisAlignedBB(to.x, to.y, to.z, to.x, to.y, to.z).grow(STRIKE_RADIUS, 2.5D, STRIKE_RADIUS);
            DamageSource lightning = new EntityDamageSource("zethur_lightning", this).setMagicDamage();
            for (EntityLivingBase victim : this.world.getEntitiesWithinAABB(EntityLivingBase.class, area, this::canAttack)) {
                double dx = victim.posX - to.x;
                double dz = victim.posZ - to.z;
                if (victim != this && dx * dx + dz * dz <= STRIKE_RADIUS * STRIKE_RADIUS
                    && trace(to, victim.getPositionVector().add(0.0D, victim.height * 0.5D, 0.0D)) == null) {
                    victim.attackEntityFrom(lightning, 16.0F);
                }
            }
        }

        private void drawLightning(WorldServer server, Vec3d from, Vec3d to) {
            Vec3d difference = to.subtract(from);
            Vec3d start = from;
            for (int segment = 1; segment <= 6; segment++) {
                Vec3d end = from.add(difference.scale(segment / 6.0D));
                if (segment != 6) {
                    end = end.add(this.rand.nextDouble() - 0.5D, 0.0D, this.rand.nextDouble() - 0.5D);
                }
                Vec3d span = end.subtract(start);
                for (int sample = 0; sample < 7; sample++) {
                    Vec3d point = start.add(span.scale(sample / 7.0D));
                    server.spawnParticle(EnumParticleTypes.END_ROD, point.x, point.y, point.z,
                        1, 0.025D, 0.0D, 0.025D, 0.0D);
                }
                start = end;
            }
            server.spawnParticle(EnumParticleTypes.CRIT_MAGIC, to.x, to.y, to.z, 16, 0.4D, 0.25D, 0.4D, 0.04D);
            this.playSound(SoundEvents.ENTITY_LIGHTNING_THUNDER, 2.0F, 1.25F);
        }

        @Nullable
        private RayTraceResult trace(Vec3d from, Vec3d to) {
            return this.world.rayTraceBlocks(from, to, false, true, false);
        }

        private void flyIdle() {
            if (this.flightGoal == null || getPositionVector().squareDistanceTo(this.flightGoal) < 2.0D
                || this.collidedHorizontally || this.ticksExisted % 70 == 0) {
                this.flightGoal = getPositionVector().add(this.rand.nextInt(25) - 12,
                    this.rand.nextInt(9) - 4, this.rand.nextInt(25) - 12);
            }
            face(this.flightGoal);
            steerTowards(this.flightGoal, 0.38D);
        }

        private void face(Vec3d position) {
            double dx = position.x - this.posX;
            double dz = position.z - this.posZ;
            if (dx * dx + dz * dz > 0.01D) {
                float yaw = (float) Math.toDegrees(MathHelper.atan2(-dx, dz));
                this.rotationYaw += MathHelper.clamp(MathHelper.wrapDegrees(yaw - this.rotationYaw), -26.0F, 26.0F);
            }
        }

        private void steerTowards(Vec3d destination, double speed) {
            double y = MathHelper.clamp(destination.y, 1.0D, this.world.getHeight() - this.height - 1.0D);
            Vec3d offset = new Vec3d(destination.x - this.posX, y - this.posY, destination.z - this.posZ);
            double distance = offset.length();
            if (distance < 0.15D) {
                slowDown();
                return;
            }
            Vec3d direction = offset.scale(1.0D / distance);
            if (!hasFlightClearance(direction)) {
                Vec3d upward = direction.add(0.0D, 1.1D, 0.0D).normalize();
                Vec3d left = direction.rotateYaw(1.0F);
                Vec3d right = direction.rotateYaw(-1.0F);
                if (upward.y > 0.0D && this.posY + this.height + 2.5D < this.world.getHeight()
                    && hasFlightClearance(upward)) {
                    direction = upward;
                } else if (hasFlightClearance(left)) {
                    direction = left;
                } else if (hasFlightClearance(right)) {
                    direction = right;
                } else {
                    slowDown();
                    return;
                }
            }
            Vec3d velocity = direction.scale(Math.min(speed, distance * 0.3D));
            this.motionX += (velocity.x - this.motionX) * STEERING;
            this.motionY += (velocity.y - this.motionY) * STEERING;
            this.motionZ += (velocity.z - this.motionZ) * STEERING;
        }

        private boolean hasFlightClearance(Vec3d direction) {
            Vec3d step = direction.scale(1.8D);
            return this.world.getCollisionBoxes(this, getEntityBoundingBox().offset(step.x, step.y, step.z)).isEmpty();
        }

        private void slowDown() {
            this.motionX *= 0.65D;
            this.motionY *= 0.65D;
            this.motionZ *= 0.65D;
        }

        private void playZephyrSound(ResourceLocation id, SoundEvent fallback, float volume) {
            SoundEvent sound = SoundEvent.REGISTRY.getObject(id);
            playSound(sound == null ? fallback : sound, volume, 0.82F);
        }

        // The server sends the cast type once; the client keeps its own animation clock.
        @Override
        public void handleStatusUpdate(byte id) {
            for (Attack attack : Attack.values()) {
                if (id == attack.status) {
                    this.chargingAttack = attack;
                    this.chargeTicks = attack.windup;
                    this.releaseTicks = 0;
                    return;
                }
            }
            if (id == END_CHARGE || id == RELEASE_ATTACK) {
                this.chargeTicks = 0;
                this.chargingAttack = null;
                this.releaseTicks = id == RELEASE_ATTACK ? RECOIL_TICKS : 0;
            } else {
                super.handleStatusUpdate(id);
            }
        }

        public float getAttackCharge(float partialTicks) {
            if (this.chargingAttack != null) {
                return MathHelper.clamp(1.0F - (this.chargeTicks - partialTicks) / this.chargingAttack.windup, 0.0F, 1.0F);
            }
            return Math.max(0.0F, (this.releaseTicks - partialTicks) / RECOIL_TICKS);
        }

        private void maintainThunderstorm() {
            if (!this.world.getWorldInfo().isRaining() || !this.world.getWorldInfo().isThundering()) {
                this.world.getWorldInfo().setRaining(true);
                this.world.getWorldInfo().setThundering(true);
                this.world.getWorldInfo().setRainTime(6000);
                this.world.getWorldInfo().setThunderTime(6000);
            }
            if (this.ticksExisted % 40 == 0) {
                AxisAlignedBB area = getEntityBoundingBox().grow(64.0D);
                for (EntityLivingBase ally : this.world.getEntitiesWithinAABB(EntityLivingBase.class, area,
                    entity -> ZEPHYR.equals(EntityList.getKey(entity)) && entity.getDistanceSq(this) <= 4096.0D)) {
                    ally.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 300, 2));
                    ally.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 300, 0));
                }
            }
            if (this.rand.nextDouble() < 5.0E-4D) {
                spawnZephyr(this.posX, this.posY - 3.0D, this.posZ);
                spawnZephyr(this.posX + 5.0D, this.posY, this.posZ);
                spawnZephyr(this.posX - 5.0D, this.posY, this.posZ);
            }
        }

        private void spawnZephyr(double x, double y, double z) {
            Entity ally = EntityList.createEntityByIDFromName(ZEPHYR, this.world);
            if (ally != null) {
                ally.setLocationAndAngles(x, y, z, this.rotationYaw, this.rotationPitch);
                BossSummons.spawn(this, ally, 12);
            }
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            return source != DamageSource.FALL && source != DamageSource.DROWN && source != DamageSource.LIGHTNING_BOLT
                && super.attackEntityFrom(source, amount);
        }

        @Override
        public void onDeath(DamageSource source) {
            super.onDeath(source);
            if (!this.world.isRemote) {
                BossSummons.clear(this);
            }
        }

        @Override
        @Nullable
        protected ResourceLocation getLootTable() {
            return new ResourceLocation("gct_additions:entities/zethur");
        }

        @Override
        protected boolean canDespawn() {
            return false;
        }

        @Override
        public boolean isNonBoss() {
            return false;
        }

        @Override
        public void addTrackingPlayer(EntityPlayerMP player) {
            super.addTrackingPlayer(player);
            this.bossInfo.addPlayer(player);
        }

        @Override
        public void removeTrackingPlayer(EntityPlayerMP player) {
            super.removeTrackingPlayer(player);
            this.bossInfo.removePlayer(player);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (this.world.isRemote) {
                if (this.chargeTicks > 0) this.chargeTicks--;
                if (this.releaseTicks > 0) this.releaseTicks--;
            } else {
                this.bossInfo.setPercent(getHealth() / getMaxHealth());
                if (isEntityAlive()) maintainThunderstorm();
            }
        }

        @Override
        protected void updateFallState(double y, boolean onGroundIn, IBlockState state, BlockPos pos) {}

        @Override
        public void setNoGravity(boolean ignored) {
            super.setNoGravity(true);
        }
    }
}
