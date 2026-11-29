package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import static net.minecraft.block.BlockDoublePlant.EnumBlockHalf.LOWER;
import static net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER;
import net.minecraft.block.BlockDoublePlant.EnumBlockHalf;

public final class AlfheimPlants {
    public static final Block ELVEN_GRASS = plant("elven_grass", new GroundPlant(false));
    public static final Block REVERSED_ELVEN_GRASS = plant("reversed_elven_grass", new GroundPlant(true));
    public static final Block ELVEN_TALLGRASS = plant("elven_tallgrass", new TallGrass(false));
    public static final Block REVERSED_ELVEN_TALLGRASS = plant("reversed_elven_tallgrass", new TallGrass(true));
    public static final Block RATZIELUS_FERN = plant("ratzielus_fern", new GroundPlant(false));
    public static final Block CAMEALUS_FERN = plant("camealus_fern", new GroundPlant(false));
    public static final Block HEPTACHROMOTUS = plant("heptachromotus", new GroundPlant(false));
    public static final Block MANAFIED_LILY = plant("manafied_lily", new GroundPlant(false));
    public static final Block ELVEN_MOSS = plant("elven_moss", new Moss());
    public static final Block ELVEN_CACTUS = plant("elven_cactus", new ElvenCactus());

    private static final Block[] PLANTS = {
            ELVEN_GRASS, REVERSED_ELVEN_GRASS, ELVEN_TALLGRASS, REVERSED_ELVEN_TALLGRASS,
            RATZIELUS_FERN, CAMEALUS_FERN, HEPTACHROMOTUS, MANAFIED_LILY, ELVEN_MOSS, ELVEN_CACTUS
    };

    private AlfheimPlants() {}

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(PLANTS);
    }

    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : PLANTS) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        for (Block block : PLANTS) {
            GctAdditionsModels.block(block);
        }
    }

    public static boolean placeTallGrass(World world, BlockPos pos, boolean reversed, int flags) {
        TallGrass grass = (TallGrass) (reversed ? REVERSED_ELVEN_TALLGRASS : ELVEN_TALLGRASS);
        if (!grass.canPlaceBlockAt(world, pos) || !world.isAirBlock(pos)) {
            return false;
        }
        if (!world.setBlockState(pos, grass.getDefaultState(), flags)) {
            return false;
        }
        grass.placeUpper(world, pos, flags);
        return true;
    }

    private static Block plant(String name, Block block) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(name);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static class GroundPlant extends BlockBush {
        private final boolean reversed;

        GroundPlant(boolean reversed) {
            this.reversed = reversed;
            setSoundType(SoundType.PLANT);
        }

        @Override
        protected boolean canSustainBush(IBlockState state) {
            Block soil = state.getBlock();
            return reversed
                    ? soil == BlockReversedAlfGrass.block || soil == BlockReversedAlfDirt.block
                    : soil == BlockAlfGrass.block || soil == BlockAlfDirt.block || super.canSustainBush(state);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            IBlockState at = world.getBlockState(pos);
            return at.getBlock().isReplaceable(world, pos) && canSustainBush(world.getBlockState(pos.down()));
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            return canSustainBush(world.getBlockState(pos.down()));
        }
    }

    private static final class TallGrass extends GroundPlant {
        private static final PropertyEnum<EnumBlockHalf> HALF = PropertyEnum.create("half", EnumBlockHalf.class);

        TallGrass(boolean reversed) {
            super(reversed);
            setDefaultState(blockState.getBaseState().withProperty(HALF, LOWER));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, HALF);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(HALF, (meta & 1) == 0 ? LOWER : UPPER);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(HALF) == UPPER ? 1 : 0;
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return pos.getY() < world.getHeight() - 1 && super.canPlaceBlockAt(world, pos)
                    && world.isAirBlock(pos.up());
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            if (state.getValue(HALF) == UPPER) {
                return isHalf(world.getBlockState(pos.down()), LOWER);
            }
            return super.canBlockStay(world, pos, state) && isHalf(world.getBlockState(pos.up()), UPPER);
        }

        @Override
        public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                ItemStack stack) {
            placeUpper(world, pos, 3);
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return state.getValue(HALF) == UPPER ? Items.AIR : super.getItemDropped(state, random, fortune);
        }

        @Override
        public void onBlockHarvested(World world, BlockPos pos, IBlockState state,
                net.minecraft.entity.player.EntityPlayer player) {
            if (player.isCreative() && state.getValue(HALF) == UPPER
                    && isHalf(world.getBlockState(pos.down()), LOWER)) {
                world.setBlockToAir(pos.down());
            }
            super.onBlockHarvested(world, pos, state, player);
        }

        private void placeUpper(World world, BlockPos pos, int flags) {
            world.setBlockState(pos.up(), getDefaultState().withProperty(HALF, UPPER), flags);
        }

        private boolean isHalf(IBlockState state, EnumBlockHalf half) {
            return state.getBlock() == this && state.getValue(HALF) == half;
        }
    }

    private static final class Moss extends Block {
        private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 1.0 / 16.0, 1);

        Moss() {
            super(Material.CARPET);
            setSoundType(SoundType.PLANT);
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return SHAPE;
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isFullCube(IBlockState state) {
            return false;
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos,
                EnumFacing face) {
            return face == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return super.canPlaceBlockAt(world, pos) && supported(world, pos);
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
            if (!world.isRemote && !supported(world, pos)) {
                world.destroyBlock(pos, true);
            }
        }

        private boolean supported(World world, BlockPos pos) {
            return world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP);
        }
    }

    private static final class ElvenCactus extends BlockCactus {
        ElvenCactus() {
            setHardness(0.4F);
            setSoundType(SoundType.CLOTH);
        }

        @Override
        public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction,
                IPlantable plant) {
            return direction == EnumFacing.UP && plant == this;
        }
    }
}
