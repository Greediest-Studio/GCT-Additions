package com.shiver.gct_additions.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public final class EntityBthdz {
    private EntityBthdz() {
    }

    public static class BthdzEntity extends EntityElementalBlaze {
        public BthdzEntity(World world) {
            super(world, "bthdz", EnumParticleTypes.CRIT_MAGIC, true);
        }

        @Override
        protected EntityElementalBolt createBolt() {
            return new BthdzProjectileEntity(world, this);
        }
    }

    public static class BthdzProjectileEntity extends EntityElementalBolt {
        public BthdzProjectileEntity(World world) {
            super(world);
        }

        public BthdzProjectileEntity(World world, double x, double y, double z) {
            super(world, x, y, z);
        }

        public BthdzProjectileEntity(World world, EntityLivingBase shooter) {
            super(world, shooter);
        }
    }
}
