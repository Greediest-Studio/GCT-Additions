package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth.DarkerLesserShoggothEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraftforge.event.ForgeEventFactory;

final class EntityAIDarkerShoggothAttack extends EntityAIAttackMelee {
    private final DarkerLesserShoggothEntity shoggoth;
    private int spitCooldown;

    EntityAIDarkerShoggothAttack(DarkerLesserShoggothEntity shoggoth) {
        super(shoggoth, 0.35D, true);
        this.shoggoth = shoggoth;
    }

    @Override
    protected double getAttackReachSqr(EntityLivingBase target) {
        float reach = shoggoth.width * 1.5F;
        return reach * reach + target.width;
    }

    @Override
    protected void checkAndPerformAttack(EntityLivingBase target, double distanceSq) {
        if (attackTick <= 0) {
            if (distanceSq <= getAttackReachSqr(target)) {
                super.checkAndPerformAttack(target, distanceSq);
            } else {
                attackTick = attackInterval;
                if (shoggoth.motionX == 0.0D && shoggoth.motionZ == 0.0D
                        && ForgeEventFactory.getMobGriefingEvent(shoggoth.world, shoggoth)) {
                    shoggoth.sprayAcid(target.posY >= shoggoth.posY);
                }
            }
        }

        int spitInterval = DarkerShoggothCompat.acidSpitFrequency();
        if (spitInterval <= 0 || (shoggoth.isChild() && !DarkerShoggothCompat.hardcore())) {
            return;
        }

        if (spitCooldown > 0) {
            spitCooldown--;
        }
        if (spitCooldown == 0 && shoggoth.getDistanceSq(target) > 32.0D) {
            spitCooldown = spitInterval;
            shoggoth.sprayAcidAt(target);
        }
    }
}
