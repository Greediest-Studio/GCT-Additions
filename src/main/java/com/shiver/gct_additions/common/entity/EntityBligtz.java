package com.shiver.gct_additions.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public final class EntityBligtz {
    private EntityBligtz() {
    }

    public static class BligtzEntity extends EntityElementalBlaze {
        public BligtzEntity(World world) {
            super(world, "bligtz", EnumParticleTypes.END_ROD, true);
        }

        @Override
        protected EntityElementalBolt createBolt() {
            return new BligtzProjectileEntity(world, this);
        }
    }

    public static class BligtzProjectileEntity extends EntityElementalBolt {
        public BligtzProjectileEntity(World world) {
            super(world);
        }

        public BligtzProjectileEntity(World world, double x, double y, double z) {
            super(world, x, y, z);
        }

        public BligtzProjectileEntity(World world, EntityLivingBase shooter) {
            super(world, shooter);
        }
    }
}
