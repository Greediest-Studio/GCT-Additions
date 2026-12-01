package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.common.blocks.BlockArcaneVisReceiver;
import com.shiver.gct_additions.common.blocks.BlockBesideVoidPortal1;
import com.shiver.gct_additions.common.blocks.BlockBesideVoidPortal2;
import com.shiver.gct_additions.common.blocks.BlockBesideVoidPortal3;
import com.shiver.gct_additions.common.blocks.BlockPrimordialPortalHolder2;
import com.shiver.gct_additions.common.blocks.BlockPrimordialStone;
import com.shiver.gct_additions.common.blocks.BlockPrimordialVisReceiver;
import com.shiver.gct_additions.common.blocks.BlockRuinHolder;
import com.shiver.gct_additions.common.blocks.BlockVoidSeedContainer;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class BesideVoidPortalDestroy {
  private BesideVoidPortalDestroy() {
  }

  public static void run(World world, int x, int y, int z) {
    if (world.isRemote) {
      return;
    }
    if (world.getBlockState(new BlockPos(x + 0, y - 1, z + 0)).getBlock() != BlockPrimordialVisReceiver.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 1, y - 1, z + 0)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 2, y - 1, z + 0)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 3, y - 1, z + 0))
      .getBlock() != BlockArcaneVisReceiver.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 1, y - 1, z + 0)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 2, y - 1, z + 0)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 3, y - 1, z + 0))
      .getBlock() != BlockArcaneVisReceiver.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y - 1, z + 1))
      .getBlock() != BlockPrimordialStone.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y - 1, z + 2)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y - 1, z + 3))
      .getBlock() != BlockArcaneVisReceiver.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y - 1, z - 1)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y - 1, z - 2))
      .getBlock() != BlockPrimordialStone.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y - 1, z - 3))
      .getBlock() != BlockArcaneVisReceiver.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 3, y + 0, z + 0))
      .getBlock() != BlockRuinHolder.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 3, y + 0, z + 0))
      .getBlock() != BlockRuinHolder.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y + 0, z + 3))
      .getBlock() != BlockRuinHolder.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y + 0, z - 3)).getBlock() != BlockRuinHolder.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 3, y + 1, z + 0))
      .getBlock() != BlockVoidSeedContainer.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 3, y + 1, z + 0))
      .getBlock() != BlockVoidSeedContainer.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y + 1, z + 3))
      .getBlock() != BlockVoidSeedContainer.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y + 1, z - 3))
      .getBlock() != BlockVoidSeedContainer.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 1, y - 1, z + 1))
      .getBlock() != BlockPrimordialStone.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 1, y - 1, z - 1))
      .getBlock() != BlockPrimordialStone.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 1, y - 1, z + 1))
      .getBlock() != BlockPrimordialStone.block.getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x - 1, y - 1, z - 1)).getBlock() != BlockPrimordialStone.block
      .getDefaultState().getBlock() || world
      .getBlockState(new BlockPos(x + 0, y + 4, z + 0))
      .getBlock() != BlockPrimordialPortalHolder2.block.getDefaultState().getBlock()) {
      clearIfPortal(world, new BlockPos(x, y + 1, z));
      clearIfPortal(world, new BlockPos(x, y + 2, z));
      clearIfPortal(world, new BlockPos(x, y + 3, z));
    }
  }

  private static void clearIfPortal(World world, BlockPos pos) {
    Block block = world.getBlockState(pos).getBlock();
    if (block == BlockBesideVoidPortal1.block
        || block == BlockBesideVoidPortal2.block
        || block == BlockBesideVoidPortal3.block) {
      world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
    }
  }
}

