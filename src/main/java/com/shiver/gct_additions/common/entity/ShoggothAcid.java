package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.common.entity.EntityAncientShoggoth.AncientShoggothEntity;
import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth.DarkerLesserShoggothEntity;
import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth.DarkerLesserShoggothProjectileEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

final class ShoggothAcid {
    static final byte SPIT_STATUS = 23;
    static final int SPIT_RECOIL_TICKS = 6;

    private ShoggothAcid() {
    }

    static EntityThrowable shoot(EntityLivingBase shooter, Entity target, Vec3d mouth, float speed, float spread) {
        return shoot(shooter, target, mouth, speed, spread, true);
    }

    static EntityThrowable shoot(EntityLivingBase shooter, Entity target, Vec3d mouth, float speed, float spread,
            boolean effects) {
        World world = shooter.world;
        if (world.isRemote) {
            return null;
        }

        double dx = target.posX - mouth.x;
        double dy = target.posY + target.getEyeHeight() - mouth.y - 1.1D;
        double dz = target.posZ - mouth.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 1.0E-6D && Math.abs(dy) < 1.0E-6D) {
            return null;
        }

        EntityThrowable projectile = DarkerShoggothCompat.createAcidProjectile(world, shooter);
        if (projectile == null) {
            projectile = new DarkerLesserShoggothProjectileEntity(world, shooter);
        }
        projectile.ignoreEntity = shooter;
        projectile.setPosition(mouth.x, mouth.y, mouth.z);
        projectile.shoot(dx, dy + horizontal * 0.2D, dz, speed, spread);
        if (!world.spawnEntity(projectile)) {
            return null;
        }

        if (effects) {
            world.setEntityState(shooter, SPIT_STATUS);
            SoundEvent sound = DarkerShoggothCompat.sound("shoot");
            shooter.playSound(sound == null ? SoundEvents.ENTITY_SLIME_SQUISH : sound,
                    1.0F, 1.0F / (shooter.getRNG().nextFloat() * 0.4F + 0.8F));
        }
        return projectile;
    }

    static void spray(EntityLivingBase shooter, boolean upward) {
        World world = shooter.world;
        if (world.isRemote) {
            return;
        }
        AxisAlignedBB area = shooter.getEntityBoundingBox().grow(1.0D, 0.0D, 1.0D);
        world.setEntityState(shooter, SPIT_STATUS);
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area,
                living -> living != null && living.isEntityAlive() && living != shooter && !isShoggoth(living))) {
            DarkerShoggothCompat.damageWithAcid(shooter, target);
        }
        if (!ForgeEventFactory.getMobGriefingEvent(world, shooter)) {
            return;
        }
        int floor = MathHelper.floor(upward ? area.maxY : area.minY);
        BlockPos min = new BlockPos(MathHelper.floor(area.minX), upward ? floor : floor - 1, MathHelper.floor(area.minZ));
        BlockPos max = new BlockPos(MathHelper.floor(area.maxX), upward ? floor + 1 : floor, MathHelper.floor(area.maxZ));
        for (BlockPos pos : BlockPos.getAllInBox(min, max)) {
            DarkerShoggothCompat.dissolveBlock(world, pos, shooter);
        }
    }

    static boolean isShoggoth(Entity entity) {
        return entity instanceof DarkerLesserShoggothEntity || entity instanceof AncientShoggothEntity
                || DarkerShoggothCompat.isNativeShoggoth(entity);
    }

    static void spawnSpitParticles(EntityLivingBase shooter, Vec3d mouth) {
        Vec3d direction = shooter.getLookVec();
        for (int i = 0; i < 8; i++) {
            shooter.world.spawnParticle(EnumParticleTypes.SLIME,
                    mouth.x + shooter.getRNG().nextDouble() * 0.5D - 0.25D,
                    mouth.y + shooter.getRNG().nextDouble() * 0.5D - 0.25D,
                    mouth.z + shooter.getRNG().nextDouble() * 0.5D - 0.25D,
                    direction.x + shooter.getRNG().nextGaussian() * 0.2D,
                    direction.y + shooter.getRNG().nextGaussian() * 0.2D,
                    direction.z + shooter.getRNG().nextGaussian() * 0.2D);
        }
    }

    static float spitRecoil(float timeRemaining) {
        float progress = MathHelper.clamp(timeRemaining / SPIT_RECOIL_TICKS, 0.0F, 1.0F);
        return MathHelper.sin(progress * ((float) Math.PI / 2.0F));
    }
}
