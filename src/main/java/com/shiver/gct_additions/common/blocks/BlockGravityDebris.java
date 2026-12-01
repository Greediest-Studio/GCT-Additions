package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.misc.registry.GctAdditionsItems;


import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

  public class BlockGravityDebris extends Block {
  public static final Block block = new BlockGravityDebris();

  public BlockGravityDebris() {
    super(Material.ROCK);
    setTranslationKey("gravity_debris");
    setSoundType(SoundType.STONE);
    setHarvestLevel("pickaxe", 11);
    setHardness(100.0F);
    setResistance(30.0F);
    setLightLevel(0.0F);
    setLightOpacity(255);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
    drops.add(new ItemStack(GctAdditionsItems.GRAVITY_SCRAP, 2));
  }

  public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
    super.onBlockAdded(world, pos, state);
    if (!world.isRemote) {
      world.scheduleUpdate(pos, this, tickRate(world));
    }
  }

  public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos fromPos) {
    super.neighborChanged(state, world, pos, neighborBlock, fromPos);
    if (!world.isRemote) {
      world.scheduleUpdate(pos, this, tickRate(world));
    }
  }

  public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
    super.updateTick(world, pos, state, random);
    if (!world.isRemote) {
      moveUpIfPossible(world, pos);
    }
  }

  public void onBlockClicked(World world, BlockPos pos, EntityPlayer entity) {
    super.onBlockClicked(world, pos, entity);
    moveUpIfPossible(world, pos);
  }

  public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
    super.onEntityCollision(world, pos, state, entity);
    moveUpIfPossible(world, pos);
  }

  public void onEntityWalk(World world, BlockPos pos, Entity entity) {
    super.onEntityWalk(world, pos, entity);
    moveUpIfPossible(world, pos);
  }

  public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer entity, EnumHand hand, EnumFacing direction, float hitX, float hitY, float hitZ) {
    super.onBlockActivated(world, pos, state, entity, hand, direction, hitX, hitY, hitZ);
    moveUpIfPossible(world, pos);
    return true;
  }

  private void moveUpIfPossible(World world, BlockPos pos) {
    if (world.isRemote || pos.getY() >= world.getHeight() - 1
        || !world.isBlockLoaded(pos.up()) || world.getBlockState(pos).getBlock() != this
        || !world.isAirBlock(pos.up())) {
      return;
    }
    // 先确认放置成功再删除原方块；新位置的 onBlockAdded 会安排下一次移动。
    if (world.setBlockState(pos.up(), getDefaultState(), 2)) {
      world.setBlockToAir(pos);
      world.notifyNeighborsOfStateChange(pos.up(), this, false);
    }
  }
}

