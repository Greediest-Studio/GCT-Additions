package com.shiver.gct_additions.common.entity;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.math.Vec3d;

final class EntityAIFlyingChaseAttack extends EntityAIBase {
    private final EntityCreature entity;
    private final double moveSpeed;
    private final double maxChaseDistanceSq;
    private final int attackCooldownTicks;
    private int nextAttackTick;

    EntityAIFlyingChaseAttack(EntityCreature entity, double moveSpeed, double maxChaseDistanceSq) {
        this(entity, moveSpeed, maxChaseDistanceSq, 20);
    }

    EntityAIFlyingChaseAttack(EntityCreature entity, double moveSpeed, double maxChaseDistanceSq,
            int attackCooldownTicks) {
        this.entity = entity;
        this.moveSpeed = moveSpeed;
        this.maxChaseDistanceSq = maxChaseDistanceSq;
        this.attackCooldownTicks = attackCooldownTicks;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase target = entity.getAttackTarget();
        return target != null && target.isEntityAlive() && entity.getDistanceSq(target) <= maxChaseDistanceSq;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return shouldExecute();
    }

    @Override
    public void startExecuting() {
        entity.getNavigator().clearPath();
        EntityLivingBase target = entity.getAttackTarget();
        if (target == null || !target.isEntityAlive()) {
            return;
        }
        Vec3d eyes = target.getPositionEyes(1.0F);
        entity.getMoveHelper().setMoveTo(eyes.x, eyes.y, eyes.z, moveSpeed);
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = entity.getAttackTarget();
        if (target == null || !target.isEntityAlive()) {
            return;
        }
        double distSq = entity.getDistanceSq(target);
        if (distSq <= getAttackReachSq(target)) {
            if (entity.ticksExisted >= nextAttackTick) {
                entity.attackEntityAsMob(target);
                nextAttackTick = entity.ticksExisted + attackCooldownTicks;
            }
        } else {
            Vec3d eyes = target.getPositionEyes(1.0F);
            entity.getMoveHelper().setMoveTo(eyes.x, eyes.y, eyes.z, moveSpeed);
        }
    }

    private double getAttackReachSq(EntityLivingBase attackTarget) {
        return entity.width * 1.5D * entity.height * 1.5D + attackTarget.height;
    }
}
