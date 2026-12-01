package com.shiver.gct_additions.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public final class EntityBninz {
    private EntityBninz() {
    }

    public static class BninzEntity extends EntityElementalBlaze {
        public BninzEntity(World world) {
            super(world, "bninz", EnumParticleTypes.PORTAL, false);
        }

        @Override
        protected EntityElementalBolt createBolt() {
            return new BninzProjectileEntity(world, this);
        }
    }

    public static class BninzProjectileEntity extends EntityElementalBolt {
        public BninzProjectileEntity(World world) {
            super(world);
        }

        public BninzProjectileEntity(World world, double x, double y, double z) {
            super(world, x, y, z);
        }

        public BninzProjectileEntity(World world, EntityLivingBase shooter) {
            super(world, shooter);
        }
    }
}
