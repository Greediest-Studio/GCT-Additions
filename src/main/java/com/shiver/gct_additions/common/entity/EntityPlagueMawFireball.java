package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.common.potions.PotionBluefire;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.common.registry.IThrowableEntity;

/** A visible, gravitational lob whose impact fans out into temporary bluefire. */
public final class EntityPlagueMawFireball extends Entity implements IProjectile, IThrowableEntity, IEntityAdditionalSpawnData {
    public static final double GRAVITY = 0.04D;
    public static final int MAX_AGE = 160;
    @Nullable private EntityLivingBase owner;
    @Nullable private UUID ownerId;
    private int age;
    private boolean bossVolley;

    public EntityPlagueMawFireball(World world) {
        super(world);
        setSize(0.70F, 0.70F);
        isImmuneToFire = true;
    }

    public EntityPlagueMawFireball(World world, EntityLivingBase shooter, Vec3d mouth) {
        this(world);
        setThrower(shooter);
        setPosition(mouth.x, mouth.y, mouth.z);
    }

    @Override protected void entityInit() {}

    @Override
    public void shoot(double x, double y, double z, float speed, float inaccuracy) {
        Vec3d normal = new Vec3d(x, y, z).normalize();
        motionX = (normal.x + rand.nextGaussian() * 0.0075D * inaccuracy) * speed;
        motionY = (normal.y + rand.nextGaussian() * 0.0075D * inaccuracy) * speed;
        motionZ = (normal.z + rand.nextGaussian() * 0.0075D * inaccuracy) * speed;
        velocityChanged = true;
    }

    @Override
    public void onUpdate() {
        // Entity's vanilla base tick queries lava inside its bounding box without
        // checking chunk availability. A projectile at the edge must stop first.
        AxisAlignedBB bounds = getEntityBoundingBox();
        if (isDead || !world.isRemote && !world.isAreaLoaded(new BlockPos(bounds.minX, bounds.minY - 0.5D, bounds.minZ),
                new BlockPos(bounds.maxX, bounds.maxY, bounds.maxZ))) { setDead(); return; }
        super.onUpdate();
        if (isDead) return;
        if (++age > MAX_AGE || posY < 0.0D || posY >= world.getHeight()) { setDead(); return; }
        Vec3d start = getPositionVector();
        Vec3d velocity = new Vec3d(motionX, motionY, motionZ);
        Vec3d desired = start.add(velocity);
        Vec3d end = PlagueMawAttacks.trace(world, start, velocity, velocity.length());
        if (!world.isRemote) {
            EntityLivingBase shooter = getThrower();
            EntityLivingBase victim = null;
            Vec3d hitPoint = end;
            double nearest = start.squareDistanceTo(end);
            AxisAlignedBB area = getEntityBoundingBox().expand(motionX, motionY, motionZ).grow(0.35D);
            for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
                if (!PlagueMawAttacks.validVictim(shooter, target)) continue;
                AxisAlignedBB box = target.getEntityBoundingBox().grow(0.25D);
                RayTraceResult hit = box.calculateIntercept(start, end);
                if (!box.contains(start) && hit == null) continue;
                Vec3d point = box.contains(start) ? start : hit.hitVec;
                double distance = start.squareDistanceTo(point);
                if (distance <= nearest) { nearest = distance; hitPoint = point; victim = target; }
            }
            if (victim != null) {
                RayTraceResult hit = new RayTraceResult(victim, hitPoint);
                if (!ForgeEventFactory.onProjectileImpact(this, hit)) {
                    impact(hitPoint, victim, shooter);
                    return;
                }
            }
            if (end.squareDistanceTo(desired) > 0.000001D) {
                // A missing chunk stops the projectile as well, without an explosion
                // or any attempt to place blocks beyond the loaded view.
                Vec3d probe = end.add(velocity.normalize().scale(0.01D));
                BlockPos min = new BlockPos(Math.min(start.x, probe.x), Math.min(start.y, probe.y), Math.min(start.z, probe.z));
                BlockPos max = new BlockPos(Math.max(start.x, probe.x), Math.max(start.y, probe.y), Math.max(start.z, probe.z));
                if (!world.isAreaLoaded(min, max)) { setDead(); return; }
                RayTraceResult hit = world.rayTraceBlocks(start, probe, false, true, false);
                if (hit == null) { setDead(); return; }
                if (!ForgeEventFactory.onProjectileImpact(this, hit)) { impact(hit.hitVec, null, shooter); return; }
                end = desired;
            }
        }
        setPosition(end.x, end.y, end.z);
        motionY -= GRAVITY;
        if (world.isRemote) {
            world.spawnParticle(EnumParticleTypes.SPELL_MOB, posX, posY, posZ, 0.10D, 0.55D, 1.0D);
        }
    }

    private void impact(Vec3d point, @Nullable EntityLivingBase victim, @Nullable EntityLivingBase shooter) {
        if (isDead) return;
        if (victim != null && victim.attackEntityFrom(DamageSource.causeThrownDamage(this, shooter).setMagicDamage(), bossVolley ? 14.0F : 8.0F)) {
            victim.addPotionEffect(new PotionEffect(PotionBluefire.potion, 100, 0, false, false));
        }
        // The point is slightly outside the hit surface so visibility checks for
        // the outward splash do not begin inside the terrain itself.
        Vec3d backwards = new Vec3d(motionX, motionY, motionZ).normalize().scale(0.025D);
        PlagueMawAttacks.splash(world, shooter, point.subtract(backwards), bossVolley);
        setDead();
    }

    @Override @Nullable
    public EntityLivingBase getThrower() {
        if (owner == null && ownerId != null && world instanceof WorldServer) {
            Entity found = ((WorldServer) world).getEntityFromUuid(ownerId);
            if (found instanceof EntityLivingBase) owner = (EntityLivingBase) found;
        }
        return owner;
    }

    @Override
    public void setThrower(@Nullable Entity shooter) {
        owner = shooter instanceof EntityLivingBase ? (EntityLivingBase) shooter : null;
        ownerId = owner == null ? null : owner.getUniqueID();
        if (owner != null) bossVolley = owner instanceof EntityTheMadMow;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (ownerId != null) tag.setUniqueId("Owner", ownerId);
        tag.setInteger("MawFireballAge", age);
        tag.setBoolean("BossVolley", bossVolley);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        owner = null;
        ownerId = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        age = Math.max(0, tag.getInteger("MawFireballAge"));
        bossVolley = tag.getBoolean("BossVolley");
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(age);
        buffer.writeDouble(motionX);
        buffer.writeDouble(motionY);
        buffer.writeDouble(motionZ);
        buffer.writeBoolean(ownerId != null);
        if (ownerId != null) { buffer.writeLong(ownerId.getMostSignificantBits()); buffer.writeLong(ownerId.getLeastSignificantBits()); }
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        age = Math.max(0, buffer.readInt());
        motionX = buffer.readDouble(); motionY = buffer.readDouble(); motionZ = buffer.readDouble();
        ownerId = buffer.readBoolean() ? new UUID(buffer.readLong(), buffer.readLong()) : null;
    }
}
