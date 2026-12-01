package com.shiver.gct_additions.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

abstract class EntityElementalBolt extends EntityThrowable {
    static final float GRAVITY = 0.005F;

    EntityElementalBolt(World world) {
        super(world);
    }

    EntityElementalBolt(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    EntityElementalBolt(World world, EntityLivingBase shooter) {
        super(world, shooter);
        ignoreEntity = shooter;
    }

    @Override
    protected float getGravityVelocity() {
        return GRAVITY;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!world.isRemote && (inGround || ticksExisted >= 100)) {
            setDead();
        }
    }

    @Override
    protected void onImpact(RayTraceResult hit) {
        if (!world.isRemote) {
            Entity victim = hit.entityHit;
            EntityLivingBase shooter = getThrower();
            if (victim != null && victim != shooter && (shooter == null || victim.getClass() != shooter.getClass())) {
                Entity source = shooter == null ? this : shooter;
                victim.attackEntityFrom(new EntityDamageSourceIndirect("arrow", this, source).setProjectile(), 5.0F);
            }
            setDead();
        }
    }
}
