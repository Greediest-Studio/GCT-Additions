package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** An environmental flame sustained by plagued stone, independently of summoned fire. */
public final class BlockPlagueBlueFire extends Block {
    public static final BlockPlagueBlueFire block = new BlockPlagueBlueFire();

    private BlockPlagueBlueFire() {
        super(Material.FIRE);
        setRegistryName(Tags.MOD_ID, "plague_blue_fire");
        setTranslationKey("plague_blue_fire");
        setCreativeTab(GctAdditionsCreativeTab.TAB);
        setSoundType(SoundType.CLOTH);
        setHardness(0.0F);
        setLightLevel(1.0F);
        setLightOpacity(0);
        setTickRandomly(true);
    }

    public static boolean canBurnOn(IBlockAccess world, BlockPos ground) {
        IBlockState support = world.getBlockState(ground);
        return ArcanePlagueBlocks.isPlagued(support.getBlock())
                && support.getMaterial().blocksMovement()
                && support.isSideSolid(world, ground, EnumFacing.UP);
    }

    public static boolean place(World world, BlockPos pos) {
        if (world.isRemote || pos.getY() < 1 || pos.getY() >= world.getHeight()
                || !world.isBlockLoaded(pos) || !canBurnOn(world, pos.down())) return false;
        IBlockState existing = world.getBlockState(pos);
        if (existing.getBlock() == block) return false;
        if (existing.getMaterial().isLiquid() || existing.getBlock().hasTileEntity(existing)
                || !existing.getBlock().isReplaceable(world, pos)) return false;
        return world.setBlockState(pos, block.getDefaultState(), 2);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return canBurnOn(world, pos.down()) && super.canPlaceBlockAt(world, pos);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        checkSupport(world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from) {
        checkSupport(world, pos);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        checkSupport(world, pos);
    }

    private static void checkSupport(World world, BlockPos pos) {
        if (!world.isRemote && !canBurnOn(world, pos.down())) world.setBlockToAir(pos);
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!world.isRemote && entity instanceof EntityLivingBase) {
            ((EntityLivingBase) entity).addPotionEffect(new PotionEffect(PotionBluefire.potion, 100, 0, false, false));
        }
    }

    @Override @Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return NULL_AABB; }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isPassable(IBlockAccess world, BlockPos pos) { return true; }
    @Override public boolean isReplaceable(IBlockAccess world, BlockPos pos) { return true; }
    @Override public int quantityDropped(Random random) { return 0; }
    @Override public boolean canDropFromExplosion(net.minecraft.world.Explosion explosion) { return false; }
    @Override public EnumPushReaction getPushReaction(IBlockState state) { return EnumPushReaction.DESTROY; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() { return BlockRenderLayer.CUTOUT; }

    @Override @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(48) == 0) world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS, 0.25F + random.nextFloat() * 0.2F,
                0.8F + random.nextFloat() * 0.25F, false);
        if (random.nextInt(3) == 0) world.spawnParticle(EnumParticleTypes.SPELL_MOB,
                pos.getX() + random.nextDouble(), pos.getY() + 0.3D + random.nextDouble() * 0.6D,
                pos.getZ() + random.nextDouble(), 0.12D, 0.65D, 1.0D);
    }
}
