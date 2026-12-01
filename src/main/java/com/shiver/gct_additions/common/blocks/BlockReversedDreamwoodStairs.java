package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

  public class BlockReversedDreamwoodStairs extends BlockStairs {
  public static final Block block = new BlockReversedDreamwoodStairs();

  public BlockReversedDreamwoodStairs() {
    super((new Block(Material.WOOD)).getDefaultState());
    setTranslationKey("reversed_dreamwood_stairs");
    setSoundType(SoundType.WOOD);
    setHarvestLevel("axe", 1);
    setHardness(2.0F);
    setResistance(2.0F);
    setLightLevel(0.0F);
    setLightOpacity(255);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  @SideOnly(Side.CLIENT)
  public BlockRenderLayer getRenderLayer() {
    return BlockRenderLayer.CUTOUT;
  }

  public boolean isOpaqueCube(IBlockState state) {
    return false;
  }

  @Override
  public float getExplosionResistance(net.minecraft.entity.Entity exploder) {
    return this.blockResistance / 5.0F;
  }
}
