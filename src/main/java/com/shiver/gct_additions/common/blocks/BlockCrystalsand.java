package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.IPlantable;

  public class BlockCrystalsand extends BlockFalling {
  public static final Block block = new BlockCrystalsand();

  public BlockCrystalsand() {
    super(Material.SAND);
    setTranslationKey("crystalsand");
    setSoundType(SoundType.SAND);
    setHarvestLevel("shovel", 0);
    setHardness(1.8F);
    setResistance(10.0F);
    setLightLevel(0.6666667F);
    setLightOpacity(255);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  @Override
  public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction,
      IPlantable plant) {
    return (direction == EnumFacing.UP && plant == StarlandPlants.CRYSTAL_CACTUS)
        || super.canSustainPlant(state, world, pos, direction, plant);
  }
}
