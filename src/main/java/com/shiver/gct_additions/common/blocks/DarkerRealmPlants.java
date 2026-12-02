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
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class DarkerRealmPlants {
    public static final Block MOSS = named("gloam_moss", new Moss());
    public static final Block SHADOW_FERN = named("shadow_fern", new CavePlant(0.0F));
    public static final Block LANTERN_MUSHROOM = named("lantern_mushroom", new CavePlant(0.34F));

    private static final Block[] BLOCKS = { MOSS, SHADOW_FERN, LANTERN_MUSHROOM };

    private DarkerRealmPlants() {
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

    public static boolean placePlant(World world, BlockPos pos, Random random) {
        if (!world.isAirBlock(pos) || world.getBlockState(pos.down()).getBlock() != MOSS) {
            return false;
        }
        Block plant = random.nextInt(4) == 0 ? LANTERN_MUSHROOM : SHADOW_FERN;
        return world.setBlockState(pos, plant.getDefaultState(), 2);
    }

    private static Block named(String name, Block block) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(name);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static final class Moss extends Block {
        private Moss() {
            super(Material.GRASS, MapColor.CYAN);
            setSoundType(SoundType.PLANT);
            setHardness(0.65F);
            setLightLevel(0.28F);
        }

        @Override
        public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos,
                EnumFacing direction, IPlantable plant) {
            return direction == EnumFacing.UP && plant instanceof CavePlant
                    || super.canSustainPlant(state, world, pos, direction, plant);
        }
    }

    private static final class CavePlant extends BlockBush {
        private CavePlant(float lightLevel) {
            setSoundType(SoundType.PLANT);
            setLightLevel(lightLevel);
        }

        @Override
        protected boolean canSustainBush(IBlockState state) {
            return state.getBlock() == MOSS;
        }
    }
}
