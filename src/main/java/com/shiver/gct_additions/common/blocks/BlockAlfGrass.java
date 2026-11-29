package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;

  public class BlockAlfGrass extends Block {
  public static final Block block = new BlockAlfGrass();

  public BlockAlfGrass() {
    super(Material.GRASS);
    setDefaultState(blockState.getBaseState().withProperty(BlockGrass.SNOWY, false));
    setTickRandomly(true);
    setTranslationKey("alf_grass");
    setSoundType(SoundType.PLANT);
    setHarvestLevel("shovel", 0);
    setHardness(0.6F);
    setResistance(0.6F);
    setLightLevel(0.0F);
    setLightOpacity(255);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  @Override
  protected BlockStateContainer createBlockState() {
    return new BlockStateContainer(this, new IProperty<?>[] { BlockGrass.SNOWY });
  }

  @Override
  public int getMetaFromState(IBlockState state) {
    return 0;
  }

  @Override
  public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
    Block above = world.getBlockState(pos.up()).getBlock();
    return state.withProperty(BlockGrass.SNOWY, above == Blocks.SNOW || above == Blocks.SNOW_LAYER);
  }

  @Override
  public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction, IPlantable plantable) {
    return Blocks.GRASS.canSustainPlant(Blocks.GRASS.getDefaultState(), world, pos, direction, plantable);
  }

  @Override
  public Item getItemDropped(IBlockState state, Random random, int fortune) {
    return Item.getItemFromBlock(BlockAlfDirt.block);
  }

  @Override
  public void onPlantGrow(IBlockState state, World world, BlockPos pos, BlockPos source) {
    world.setBlockState(pos, BlockAlfDirt.block.getDefaultState(), 2);
  }

  @Override
  public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
    if (world.isRemote || !world.isAreaLoaded(pos, 3)) {
      return;
    }
    BlockPos above = pos.up();
    int light = world.getLightFromNeighbors(above);
    if (light < 4 && world.getBlockState(above).getLightOpacity(world, above) > 2) {
      world.setBlockState(pos, BlockAlfDirt.block.getDefaultState());
    } else if (light >= 9) {
      for (int i = 0; i < 4; i++) {
        BlockPos dirt = pos.add(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
        if (dirt.getY() < 0 || dirt.getY() >= world.getHeight()) {
          continue;
        }
        BlockPos cover = dirt.up();
        if (world.getBlockState(dirt).getBlock() == BlockAlfDirt.block
            && world.getLightFromNeighbors(cover) >= 4
            && world.getBlockState(cover).getLightOpacity(world, cover) <= 2) {
          world.setBlockState(dirt, getDefaultState());
        }
      }
    }
  }

}
