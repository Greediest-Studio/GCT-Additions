package com.shiver.gct_additions.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public final class EntityBnatuz {
    private EntityBnatuz() {
    }

    public static class BnatuzEntity extends EntityElementalBlaze {
        public BnatuzEntity(World world) {
            super(world, "bnatuz", EnumParticleTypes.VILLAGER_HAPPY, false);
        }

        @Override
        protected EntityElementalBolt createBolt() {
            return new BnatuzProjectileEntity(world, this);
        }
    }

    public static class BnatuzProjectileEntity extends EntityElementalBolt {
        public BnatuzProjectileEntity(World world) {
            super(world);
        }

        public BnatuzProjectileEntity(World world, double x, double y, double z) {
            super(world, x, y, z);
        }

        public BnatuzProjectileEntity(World world, EntityLivingBase shooter) {
            super(world, shooter);
        }
    }
}
