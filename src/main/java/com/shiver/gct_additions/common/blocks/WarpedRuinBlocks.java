package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class WarpedRuinBlocks {
    public static final Block BOG_CRUST = surface("warped_bog_crust", Material.GROUND, MapColor.BROWN, SoundType.GROUND, 0.8F);
    public static final Block RIFT_SHALE = surface("warped_rift_shale", Material.ROCK, MapColor.GRAY, SoundType.STONE, 2.2F);
    public static final Block FARSTONE = surface("warped_farstone", Material.ROCK, MapColor.PURPLE, SoundType.STONE, 2.8F);
    public static final Block BOG_FUNGUS = named("warped_bog_fungus", new WarpedPlant(false));
    public static final Block FLESH_BLOOM = named("warped_flesh_bloom", new WarpedPlant(false));
    public static final Block RIFT_VINE = named("warped_rift_vine", new WarpedPlant(true));

    private static final Block[] BLOCKS = { BOG_CRUST, RIFT_SHALE, FARSTONE, BOG_FUNGUS, FLESH_BLOOM, RIFT_VINE };

    private WarpedRuinBlocks() {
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
        for (Block block : BLOCKS) {
            GctAdditionsModels.block(block);
        }
    }

    public static boolean placeGroundPlant(World world, BlockPos pos, Random random) {
        if (!world.isAirBlock(pos)) {
            return false;
        }
        Block soil = world.getBlockState(pos.down()).getBlock();
        if (soil != BOG_CRUST && soil != FARSTONE) {
            return false;
        }
        Block plant = soil == BOG_CRUST && random.nextInt(3) != 0 ? BOG_FUNGUS : FLESH_BLOOM;
        return world.setBlockState(pos, plant.getDefaultState(), 2);
    }

    public static boolean placeHangingVine(World world, BlockPos pos, Random random) {
        if (!world.isAirBlock(pos) || !supportsVine(world.getBlockState(pos.up()).getBlock())) {
            return false;
        }

        int length = 1 + random.nextInt(4);
        boolean placed = false;
        for (int segment = 0; segment < length && pos.getY() > 0 && world.isAirBlock(pos); segment++, pos = pos.down()) {
            if (!world.setBlockState(pos, RIFT_VINE.getDefaultState(), 2)) {
                break;
            }
            placed = true;
        }
        return placed;
    }

    private static boolean supportsVine(Block block) {
        return block == BlockWarprack.block || block == RIFT_SHALE || block == FARSTONE;
    }

    private static Block surface(String name, Material material, MapColor color, SoundType sound, float hardness) {
        return named(name, new Surface(material, color, sound, hardness));
    }

    private static Block named(String name, Block block) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(name);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static final class Surface extends Block {
        private Surface(Material material, MapColor color, SoundType sound, float hardness) {
            super(material, color);
            setSoundType(sound);
            setHardness(hardness);
            setResistance(hardness * 2.0F);
            setHarvestLevel(material == Material.ROCK ? "pickaxe" : "shovel", 0);
        }
    }

    private static final class WarpedPlant extends BlockBush {
        private static final AxisAlignedBB GROUND_BOUNDS = new AxisAlignedBB(0.125D, 0.0D, 0.125D, 0.875D, 0.9375D, 0.875D);
        private static final AxisAlignedBB VINE_BOUNDS = new AxisAlignedBB(0.1875D, 0.0D, 0.1875D, 0.8125D, 1.0D, 0.8125D);
        private final boolean hanging;

        private WarpedPlant(boolean hanging) {
            this.hanging = hanging;
            setSoundType(SoundType.PLANT);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return world.getBlockState(pos).getBlock().isReplaceable(world, pos) && canBlockStay(world, pos, getDefaultState());
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            if (hanging) {
                Block ceiling = world.getBlockState(pos.up()).getBlock();
                return supportsVine(ceiling) || ceiling == this;
            }
            Block soil = world.getBlockState(pos.down()).getBlock();
            return soil == BOG_CRUST || soil == FARSTONE && this == FLESH_BLOOM;
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return hanging ? VINE_BOUNDS : GROUND_BOUNDS;
        }
    }
}
