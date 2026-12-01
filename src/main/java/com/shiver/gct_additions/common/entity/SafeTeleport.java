package com.shiver.gct_additions.common.entity;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 只检查已加载地形；一次技能共享查询预算，虚空中也不会全高度反复扫描。 */
public final class SafeTeleport {
    private SafeTeleport() {}

    public static final class Search {
        private int remaining;

        public Search(int budget) {
            remaining = budget;
        }

        @Nullable
        public BlockPos groundBelow(EntityLivingBase entity, double x, double z, int maxY) {
            World world = entity.world;
            BlockPos column = new BlockPos(x, 0, z);
            if (!world.isBlockLoaded(column)) return null;
            int top = Math.min(Math.min(maxY, world.getHeight() - 2), world.getHeight(column.getX(), column.getZ()));
            // 高度图跳过天空，单列最多检查 32 层，所有列共用剩余预算。
            for (int y = top; y > 0 && y > top - 32 && remaining > 0; y--) {
                remaining--;
                BlockPos feet = new BlockPos(x, y, z);
                if (canStandAt(entity, x, y, z)) return feet;
            }
            return null;
        }
    }

    public static boolean canStandAt(EntityLivingBase entity, double x, int y, double z) {
        World world = entity.world;
        AxisAlignedBB box = entity.getEntityBoundingBox().offset(x - entity.posX, y - entity.posY, z - entity.posZ);
        BlockPos min = new BlockPos(box.minX - 1, y - 1, box.minZ - 1);
        BlockPos max = new BlockPos(box.maxX + 1, box.maxY + 1, box.maxZ + 1);
        if (y < 1 || box.maxY >= world.getHeight() || !world.isAreaLoaded(min, max)
                || !world.getWorldBorder().contains(box)) return false;
        BlockPos ground = new BlockPos(x, y - 1, z);
        IBlockState state = world.getBlockState(ground);
        return state.isSideSolid(world, ground, EnumFacing.UP)
                && world.getCollisionBoxes(entity, box).isEmpty()
                && !world.containsAnyLiquid(box)
                && world.checkNoEntityCollision(box, entity);
    }
}
