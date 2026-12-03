package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockWall;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Local stone used by the ruined settlements in the Warped Ruin. */
public final class WarpedRuinMasonry {
    public static final Family WARPED = new Family("warped_stone", MapColor.PURPLE, 3.5F);
    public static final Family RIFT = new Family("rift_shale", MapColor.GRAY, 2.8F);
    private static final Family[] FAMILIES = { WARPED, RIFT };

    private WarpedRuinMasonry() {}

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        for (Family family : FAMILIES) {
            family.registerBlocks(event);
        }
    }

    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Family family : FAMILIES) {
            family.registerItems(event);
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        for (Family family : FAMILIES) {
            family.registerModels();
        }
    }

    public static void registerSmelting() {
        for (Family family : FAMILIES) {
            GameRegistry.addSmelting(new ItemStack(family.bricks), new ItemStack(family.cracked), 0.1F);
        }
    }

    public static final class Family {
        public final Block bricks;
        public final Block cracked;
        public final Block mossy;
        public final Block chiseled;
        public final Block pillar;
        public final Block stairs;
        public final Block slab;
        public final Block doubleSlab;
        public final Block wall;
        private final Block[] visibleBlocks;

        public Family(String prefix, MapColor color, float hardness) {
            bricks = configure(new MasonryBlock(color), prefix + "_bricks", hardness);
            cracked = configure(new MasonryBlock(color), "cracked_" + prefix + "_bricks", hardness);
            mossy = configure(new MasonryBlock(color), "mossy_" + prefix + "_bricks", hardness);
            chiseled = configure(new MasonryBlock(color), "chiseled_" + prefix + "_bricks", hardness);
            pillar = configure(new MasonryPillar(color), prefix + "_brick_pillar", hardness);
            stairs = configure(new MasonryStairs(bricks.getDefaultState()), prefix + "_brick_stairs", hardness);
            slab = configure(new MasonrySlab(), prefix + "_brick_slab", hardness);
            doubleSlab = configure(new DoubleMasonrySlab((MasonrySlab) slab), prefix + "_brick_double_slab", hardness);
            doubleSlab.setCreativeTab(null);
            wall = configure(new MasonryWall(bricks), prefix + "_brick_wall", hardness);
            visibleBlocks = new Block[] { bricks, cracked, mossy, chiseled, pillar, stairs, slab, wall };
        }

        public void registerBlocks(RegistryEvent.Register<Block> event) {
            event.getRegistry().registerAll(visibleBlocks);
            event.getRegistry().register(doubleSlab);
        }

        public void registerItems(RegistryEvent.Register<Item> event) {
            for (Block block : visibleBlocks) {
                Item item = block == slab ? new ItemSlab(block, (BlockSlab) slab, (BlockSlab) doubleSlab) : new ItemBlock(block);
                event.getRegistry().register(item.setRegistryName(block.getRegistryName()));
            }
        }

        @SideOnly(Side.CLIENT)
        public void registerModels() {
            for (Block block : visibleBlocks) {
                GctAdditionsModels.block(block);
            }
        }
    }

    private static <T extends Block> T configure(T block, String name, float hardness) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(name);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        block.setHardness(hardness);
        block.setResistance(15.0F);
        block.setHarvestLevel("pickaxe", 1);
        return block;
    }

    private static final class MasonryBlock extends Block {
        private MasonryBlock(MapColor color) {
            super(Material.ROCK, color);
            setSoundType(SoundType.STONE);
        }
    }

    private static final class MasonryPillar extends BlockRotatedPillar {
        private MasonryPillar(MapColor color) {
            super(Material.ROCK, color);
            setSoundType(SoundType.STONE);
        }
    }

    private static final class MasonryStairs extends BlockStairs {
        private MasonryStairs(IBlockState state) {
            super(state);
            setSoundType(SoundType.STONE);
            useNeighborBrightness = true;
        }
    }

    private static final class MasonryWall extends BlockWall {
        private MasonryWall(Block block) {
            super(block);
            setSoundType(SoundType.STONE);
            useNeighborBrightness = true;
        }

        @Override
        public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
            items.add(new ItemStack(this));
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState();
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return 0;
        }

        @Override
        public int damageDropped(IBlockState state) {
            return 0;
        }
    }

    private static class MasonrySlab extends BlockSlab {
        private static final PropertyEnum<Variant> VARIANT = PropertyEnum.create("variant", Variant.class);

        private MasonrySlab() {
            super(Material.ROCK);
            setSoundType(SoundType.STONE);
            IBlockState base = blockState.getBaseState().withProperty(VARIANT, Variant.DEFAULT);
            setDefaultState(isDouble() ? base : base.withProperty(HALF, EnumBlockHalf.BOTTOM));
            useNeighborBrightness = !isDouble();
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return isDouble() ? new BlockStateContainer(this, VARIANT) : new BlockStateContainer(this, HALF, VARIANT);
        }

        @Override
        public boolean isDouble() {
            return false;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return isDouble() || (meta & 8) == 0 ? getDefaultState()
                    : getDefaultState().withProperty(HALF, EnumBlockHalf.TOP);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return !isDouble() && state.getValue(HALF) == EnumBlockHalf.TOP ? 8 : 0;
        }

        @Override
        public int damageDropped(IBlockState state) {
            return 0;
        }

        @Override
        public String getTranslationKey(int meta) {
            return getTranslationKey();
        }

        @Override
        public IProperty<?> getVariantProperty() {
            return VARIANT;
        }

        @Override
        public Comparable<?> getTypeForItem(ItemStack stack) {
            return Variant.DEFAULT;
        }
    }

    private static final class DoubleMasonrySlab extends MasonrySlab {
        private final MasonrySlab single;

        private DoubleMasonrySlab(MasonrySlab single) {
            this.single = single;
        }

        @Override
        public boolean isDouble() {
            return true;
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return Item.getItemFromBlock(single);
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(single);
        }
    }

    private enum Variant implements IStringSerializable {
        DEFAULT;

        @Override
        public String getName() {
            return "default";
        }
    }
}
