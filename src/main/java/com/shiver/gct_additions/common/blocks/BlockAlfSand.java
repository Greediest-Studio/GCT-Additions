package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSand;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.IPlantable;

  public class BlockAlfSand extends BlockSand {
  public static final Block block = new BlockAlfSand();

  public BlockAlfSand() {
    setTranslationKey("alf_sand");
    setSoundType(SoundType.SAND);
    setHarvestLevel("shovel", 0);
    setHardness(0.5F);
    setResistance(0.5F);
    setLightLevel(0.0F);
    setLightOpacity(255);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  @Override
  public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction,
      IPlantable plant) {
    return (direction == EnumFacing.UP && plant == AlfheimPlants.ELVEN_CACTUS)
        || Blocks.SAND.canSustainPlant(Blocks.SAND.getDefaultState(), world, pos, direction, plant);
  }

  @Override
  public IBlockState getStateFromMeta(int meta) {
    return getDefaultState();
  }

  @Override
  public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
    items.add(new ItemStack(this));
  }
}
