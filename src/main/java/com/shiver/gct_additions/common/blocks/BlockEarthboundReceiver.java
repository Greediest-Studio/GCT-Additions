package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.GctAdditions;

import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;

import java.util.Random;
import com.shiver.gct_additions.GctAdditions;
import com.shiver.gct_additions.client.gui.GuiEarthbound;
import com.shiver.gct_additions.common.events.EarthboundReceiverParticle;
import com.shiver.gct_additions.common.tile.TileEntityEarthboundReceiver;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

  public class BlockEarthboundReceiver extends Block implements ITileEntityProvider {
  private static final AxisAlignedBB BOUNDS = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.7D, 1.0D);
  public static final Block block = new BlockEarthboundReceiver();
public BlockEarthboundReceiver() {
    super(Material.ROCK);
    setTranslationKey("earthbound_receiver");
    setSoundType(SoundType.STONE);
    setHarvestLevel("pickaxe", 5);
    setHardness(10.0F);
    setResistance(10.0F);
    setLightLevel(0.0F);
    setLightOpacity(0);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  @SideOnly(Side.CLIENT)
  public BlockRenderLayer getRenderLayer() {
    return BlockRenderLayer.CUTOUT;
  }

  public boolean isFullCube(IBlockState state) {
    return false;
  }

  public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
    return BOUNDS;
  }

  public boolean isOpaqueCube(IBlockState state) {
    return false;
  }

  public TileEntity createNewTileEntity(World worldIn, int meta) {
    return new TileEntityEarthboundReceiver();
  }

  public boolean eventReceived(IBlockState state, World worldIn, BlockPos pos, int eventID, int eventParam) {
    super.eventReceived(state, worldIn, pos, eventID, eventParam);
    TileEntity tileentity = worldIn.getTileEntity(pos);
    return (tileentity == null) ? false : tileentity.receiveClientEvent(eventID, eventParam);
  }

  public EnumBlockRenderType getRenderType(IBlockState state) {
    return EnumBlockRenderType.MODEL;
  }

  public void breakBlock(World world, BlockPos pos, IBlockState state) {
    TileEntity tileentity = world.getTileEntity(pos);
    if (tileentity instanceof TileEntityEarthboundReceiver)
      InventoryHelper.dropInventoryItems(world, pos, (IInventory)tileentity);
    world.removeTileEntity(pos);
    world.updateComparatorOutputLevel(pos, this);
    super.breakBlock(world, pos, state);
  }

  public boolean hasComparatorInputOverride(IBlockState state) {
    return true;
  }

  public int getComparatorInputOverride(IBlockState blockState, World worldIn, BlockPos pos) {
    TileEntity tileentity = worldIn.getTileEntity(pos);
    if (tileentity instanceof TileEntityEarthboundReceiver)
      return Container.calcRedstoneFromInventory((IInventory)tileentity);
    return 0;
  }

  @SideOnly(Side.CLIENT)
  public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
    super.randomDisplayTick(state, world, pos, random);
    // cleaned up client reference
    int x = pos.getX();
    int y = pos.getY();
    int z = pos.getZ();
    int i = x;
    int j = y;
    int k = z;
    if (EarthboundReceiverParticle.run(world, x, y, z)) {
      for (int l = 0; l < 4; l++) {
        double d0 = i + 0.5D + (random.nextFloat() - 0.5D) * 0.5D * 20.0D;
        double d1 = j + 0.7D + (random.nextFloat() - 0.5D) * 0.5D + 0.5D;
        double d2 = k + 0.5D + (random.nextFloat() - 0.5D) * 0.5D * 20.0D;
        world.spawnParticle(EnumParticleTypes.SLIME, d0, d1, d2, 0.0D, 0.0D, 0.0D, new int[0]);
      }
    }
  }

  public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer entity, EnumHand hand, EnumFacing direction, float hitX, float hitY, float hitZ) {
    super.onBlockActivated(world, pos, state, entity, hand, direction, hitX, hitY, hitZ);
    int x = pos.getX();
    int y = pos.getY();
    int z = pos.getZ();
    if (entity instanceof EntityPlayer)
      entity.openGui(GctAdditions.INSTANCE, GuiEarthbound.GUIID, world, x, y, z);
    return true;
  }
}
