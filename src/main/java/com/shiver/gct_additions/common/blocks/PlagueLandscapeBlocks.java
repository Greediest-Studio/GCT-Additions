package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Permanent, naturally inert rock left by the spellplague's advancing front. */
public final class PlagueLandscapeBlocks {
    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final Block SPINE_ROCK = named("plague_spine_rock", new LandscapeRock(3.5F, 8.0F / 15.0F));
    public static final Block TIP = named("plague_spine_tip", new SpineTip());
    public static final Block RUBBLE = named("plague_rubble", new Rubble());
    public static final Block SCARRED_GROUND = named("plague_scarred_ground", new LandscapeRock(2.8F, 4.0F / 15.0F));
    private static final Block[] BLOCKS = {SPINE_ROCK, TIP, RUBBLE, SCARRED_GROUND};

    private PlagueLandscapeBlocks() {}

    public static boolean isLandscape(Block block) {
        return block == SPINE_ROCK || block == TIP || block == RUBBLE || block == SCARRED_GROUND;
    }

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(BLOCKS);
    }

    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : BLOCKS) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        for (Block block : BLOCKS) GctAdditionsModels.block(block);
    }

    private static Block named(String name, Block block) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(name);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static class LandscapeRock extends Block {
        LandscapeRock(float hardness, float light) {
            super(Material.ROCK, MapColor.GRAY);
            setSoundType(SoundType.STONE);
            setHardness(hardness);
            setResistance(hardness * 3.0F);
            setHarvestLevel("pickaxe", 1);
            setLightLevel(light);
        }
    }

    private static final class SpineTip extends LandscapeRock {
        private static final AxisAlignedBB BOUNDS = new AxisAlignedBB(0.125D, 0.0D, 0.125D, 0.875D, 1.0D, 0.9375D);

        SpineTip() {
            super(3.0F, 9.0F / 15.0F);
            setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
            setLightOpacity(0);
        }

        @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, FACING); }
        @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)); }
        @Override public int getMetaFromState(IBlockState state) { return state.getValue(FACING).getHorizontalIndex(); }
        @Override public IBlockState withRotation(IBlockState state, Rotation rotation) { return state.withProperty(FACING, rotation.rotate(state.getValue(FACING))); }
        @Override public IBlockState withMirror(IBlockState state, Mirror mirror) { return withRotation(state, mirror.toRotation(state.getValue(FACING))); }

        @Override
        public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
            return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
        }

        @Override public boolean isFullCube(IBlockState state) { return false; }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
        @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) { return BlockFaceShape.UNDEFINED; }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            switch (state.getValue(FACING)) {
                case EAST: return new AxisAlignedBB(0.0625D, 0, 0.125D, 0.875D, 1, 0.875D);
                case SOUTH: return new AxisAlignedBB(0.125D, 0, 0.0625D, 0.875D, 1, 0.875D);
                case WEST: return new AxisAlignedBB(0.125D, 0, 0.125D, 0.9375D, 1, 0.875D);
                default: return BOUNDS;
            }
        }
    }

    private static final class Rubble extends LandscapeRock {
        private static final AxisAlignedBB BOUNDS = new AxisAlignedBB(0.0625D, 0.0D, 0.125D, 0.9375D, 0.375D, 0.9375D);

        Rubble() {
            super(1.2F, 2.0F / 15.0F);
            setLightOpacity(0);
        }

        @Override public boolean isFullCube(IBlockState state) { return false; }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
        @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return BOUNDS; }
        @Override @Nullable public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return BOUNDS; }
        @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) { return BlockFaceShape.UNDEFINED; }
    }
}
