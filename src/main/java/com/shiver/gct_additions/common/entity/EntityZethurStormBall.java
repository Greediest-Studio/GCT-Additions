package com.shiver.gct_additions.common.entity;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.registry.IThrowableEntity;

public final class EntityZethurStormBall extends Entity implements IProjectile, IThrowableEntity {
    private static final DataParameter<Boolean> EXPLOSIVE =
            EntityDataManager.createKey(EntityZethurStormBall.class, DataSerializers.BOOLEAN);
    private static final ResourceLocation SENTRY_BOOTS = new ResourceLocation("aether_legacy", "sentry_boots");
    private static final int MAX_AGE = 160;
    public static final double THUNDER_BALL_GRAVITY = 0.055D;
    private static final double AIR_DRAG = 0.99D;

    @Nullable
    private UUID ownerId;
    @Nullable
    private EntityLivingBase owner;
    private int age;

    public EntityZethurStormBall(World world) {
        super(world);
        setSize(0.8F, 0.8F);
        this.isImmuneToFire = true;
    }

    public EntityZethurStormBall(World world, EntityLivingBase owner, boolean explosive) {
        this(world);
        setThrower(owner);
        this.dataManager.set(EXPLOSIVE, explosive);
        setPosition(owner.posX, owner.posY + owner.getEyeHeight(), owner.posZ);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(EXPLOSIVE, false);
    }

    public boolean isExplosive() {
        return this.dataManager.get(EXPLOSIVE);
    }

    @Override
    public void shoot(double x, double y, double z, float speed, float inaccuracy) {
        Vec3d direction = new Vec3d(x, y, z).normalize();
        double spread = 0.0075D * inaccuracy;
        this.motionX = (direction.x + this.rand.nextGaussian() * spread) * speed;
        this.motionY = (direction.y + this.rand.nextGaussian() * spread) * speed;
        this.motionZ = (direction.z + this.rand.nextGaussian() * spread) * speed;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.isDead) {
            return;
        }

        boolean explosive = isExplosive();
        if (this.world.isRemote) {
            EnumParticleTypes trail = explosive ? EnumParticleTypes.SMOKE_NORMAL : EnumParticleTypes.CLOUD;
            this.world.spawnParticle(trail, this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D);
        } else {
            if (++this.age > MAX_AGE) {
                setDead();
                return;
            }
            EntityLivingBase shooter = getThrower();
            RayTraceResult hit = ProjectileHelper.forwardsRaycast(this, !explosive, false, shooter);
            if (hit != null && !ForgeEventFactory.onProjectileImpact(this, hit)) {
                if (explosive) {
                    Vec3d center = hit.hitVec.add(new Vec3d(hit.sideHit.getDirectionVec()).scale(0.02D));
                    boolean griefing = ForgeEventFactory.getMobGriefingEvent(this.world, shooter == null ? this : shooter);
                    this.world.newExplosion(shooter, center.x, center.y, center.z, 3.5F, false, griefing);
                } else if (hit.entityHit instanceof EntityLivingBase) {
                    hitWithWind((EntityLivingBase) hit.entityHit, shooter);
                }
                setDead();
                return;
            }
        }

        setPosition(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        double drag = this.isInWater() ? 0.8D : AIR_DRAG;
        this.motionX *= drag;
        this.motionY *= drag;
        this.motionZ *= drag;
        if (explosive) {
            this.motionY -= THUNDER_BALL_GRAVITY;
        }
    }

    private void hitWithWind(EntityLivingBase target, @Nullable EntityLivingBase shooter) {
        if (target instanceof EntityPlayer) {
            ItemStack boots = ((EntityPlayer) target).inventory.armorInventory.get(0);
            if (!boots.isEmpty() && SENTRY_BOOTS.equals(boots.getItem().getRegistryName())) {
                return;
            }
        }
        if (target.attackEntityFrom(DamageSource.causeThrownDamage(this, shooter), 6.0F)) {
            target.addVelocity(this.motionX * 0.65D, 0.5D, this.motionZ * 0.65D);
            target.velocityChanged = true;
        }
    }

    @Override
    @Nullable
    public EntityLivingBase getThrower() {
        if (this.owner == null && this.ownerId != null && this.world instanceof WorldServer) {
            Entity entity = ((WorldServer) this.world).getEntityFromUuid(this.ownerId);
            if (entity instanceof EntityLivingBase) {
                this.owner = (EntityLivingBase) entity;
            }
        }
        return this.owner;
    }

    @Override
    public void setThrower(@Nullable Entity thrower) {
        this.owner = thrower instanceof EntityLivingBase ? (EntityLivingBase) thrower : null;
        this.ownerId = this.owner == null ? null : this.owner.getUniqueID();
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.dataManager.set(EXPLOSIVE, tag.getBoolean("Explosive"));
        this.owner = null;
        this.ownerId = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        this.age = tag.getInteger("Age");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setBoolean("Explosive", isExplosive());
        if (this.ownerId != null) {
            tag.setUniqueId("Owner", this.ownerId);
        }
        tag.setInteger("Age", this.age);
    }
}
