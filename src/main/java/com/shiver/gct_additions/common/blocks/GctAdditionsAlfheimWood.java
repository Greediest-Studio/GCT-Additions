package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class GctAdditionsAlfheimWood {
    private GctAdditionsAlfheimWood() {
    }

    public enum Species {
        ELVEN_OAK("elven_oak"),
        SPIRITUAL("spiritual"),
        AEROFEATH("aerofeath"),
        YOD("yod"),
        ELVEN_BUSH("elven_bush"),
        RED("red_elven_tree"),
        ORANGE("orange_elven_tree"),
        YELLOW("yellow_elven_tree"),
        GREEN("green_elven_tree"),
        CYAN("cyan_elven_tree"),
        BLUE("blue_elven_tree"),
        PURPLE("purple_elven_tree");

        public final Block log;
        public final Block leaves;
        private final Block plank;
        private final ElvenSlab slab;
        private final ElvenSlab doubleSlab;
        private final Block stairs;
        private final Block fence;
        private final Block fenceGate;

        Species(String name) {
            String logId = name + "_log";
            String leavesId = name + "_leaves";
            this.log = new ElvenLog(logId).setRegistryName(Tags.MOD_ID, logId);
            this.leaves = new GctAdditionsLeavesBlock(leavesId).setRegistryName(Tags.MOD_ID, leavesId);
            this.plank = woodBlock(new ElvenPlank(), name + "_plank");
            this.slab = woodBlock(new ElvenSlab(), name + "_slab");
            this.doubleSlab = woodBlock(new DoubleElvenSlab(this.slab), name + "_slab_double");
            this.doubleSlab.setCreativeTab(null);
            this.stairs = woodBlock(new ElvenStairs(this.plank.getDefaultState()), name + "_stairs");
            this.fence = woodBlock(new ElvenFence(), name + "_fence");
            this.fenceGate = woodBlock(new ElvenFenceGate(), name + "_fence_gate");
        }
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        for (Species wood : Species.values()) {
            event.getRegistry().registerAll(wood.log, wood.leaves, wood.plank, wood.slab, wood.doubleSlab,
                    wood.stairs, wood.fence, wood.fenceGate);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Species wood : Species.values()) {
            event.getRegistry().registerAll(
                    new ItemBlock(wood.log).setRegistryName(wood.log.getRegistryName()),
                    new ItemBlock(wood.leaves).setRegistryName(wood.leaves.getRegistryName()),
                    new ItemBlock(wood.plank).setRegistryName(wood.plank.getRegistryName()),
                    new ItemSlab(wood.slab, wood.slab, wood.doubleSlab).setRegistryName(wood.slab.getRegistryName()),
                    new ItemBlock(wood.stairs).setRegistryName(wood.stairs.getRegistryName()),
                    new ItemBlock(wood.fence).setRegistryName(wood.fence.getRegistryName()),
                    new ItemBlock(wood.fenceGate).setRegistryName(wood.fenceGate.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Species wood : Species.values()) {
            GctAdditionsModels.block(wood.log);
            GctAdditionsModels.block(wood.leaves);
            GctAdditionsModels.block(wood.plank);
            GctAdditionsModels.block(wood.slab);
            GctAdditionsModels.block(wood.stairs);
            GctAdditionsModels.block(wood.fence);
            GctAdditionsModels.block(wood.fenceGate);
        }
    }

    public static void registerOreDictionary() {
        for (Species wood : Species.values()) {
            OreDictionary.registerOre("logWood", new ItemStack(wood.log, 1, OreDictionary.WILDCARD_VALUE));
            OreDictionary.registerOre("plankWood", wood.plank);
            OreDictionary.registerOre("slabWood", wood.slab);
            OreDictionary.registerOre("stairWood", wood.stairs);
            OreDictionary.registerOre("fenceWood", wood.fence);
            OreDictionary.registerOre("fenceGateWood", wood.fenceGate);
        }
    }

    private static <T extends Block> T woodBlock(T block, String id) {
        block.setRegistryName(Tags.MOD_ID, id);
        block.setTranslationKey(id);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        block.setHardness(2.0F);
        block.setResistance(5.0F);
        block.setHarvestLevel("axe", 0);
        return block;
    }

    private static final class ElvenPlank extends Block {
        ElvenPlank() {
            super(Material.WOOD);
            setSoundType(SoundType.WOOD);
        }
    }

    private static final class ElvenFence extends BlockFence {
        ElvenFence() {
            super(Material.WOOD, Material.WOOD.getMaterialMapColor());
            setSoundType(SoundType.WOOD);
        }
    }

    private static final class ElvenFenceGate extends BlockFenceGate {
        ElvenFenceGate() {
            super(BlockPlanks.EnumType.OAK);
            setSoundType(SoundType.WOOD);
        }
    }

    private static final class ElvenStairs extends BlockStairs {
        ElvenStairs(IBlockState plank) {
            super(plank);
        }
    }

    private static class ElvenSlab extends BlockSlab {
        private static final PropertyEnum<Variant> VARIANT = PropertyEnum.create("variant", Variant.class);

        ElvenSlab() {
            super(Material.WOOD);
            setSoundType(SoundType.WOOD);
            IBlockState state = blockState.getBaseState().withProperty(VARIANT, Variant.DEFAULT);
            setDefaultState(isDouble() ? state : state.withProperty(HALF, EnumBlockHalf.BOTTOM));
            useNeighborBrightness = !isDouble();
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return isDouble() ? new BlockStateContainer(this, VARIANT) : new BlockStateContainer(this, HALF, VARIANT);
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
        public boolean isDouble() {
            return false;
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

        private enum Variant implements IStringSerializable {
            DEFAULT;

            @Override
            public String getName() {
                return "default";
            }
        }
    }

    private static final class DoubleElvenSlab extends ElvenSlab {
        private final ElvenSlab single;

        DoubleElvenSlab(ElvenSlab single) {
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

    private static final class ElvenLog extends BlockLog {
        private ElvenLog(String name) {
            setTranslationKey(name);
            setCreativeTab(GctAdditionsCreativeTab.TAB);
            setDefaultState(blockState.getBaseState().withProperty(LOG_AXIS, EnumAxis.Y));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, LOG_AXIS);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            switch (meta & 12) {
                case 4:
                    return getDefaultState().withProperty(LOG_AXIS, EnumAxis.X);
                case 8:
                    return getDefaultState().withProperty(LOG_AXIS, EnumAxis.Z);
                case 12:
                    return getDefaultState().withProperty(LOG_AXIS, EnumAxis.NONE);
                default:
                    return getDefaultState();
            }
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            switch (state.getValue(LOG_AXIS)) {
                case X:
                    return 4;
                case Z:
                    return 8;
                case NONE:
                    return 12;
                default:
                    return 0;
            }
        }
    }
}
