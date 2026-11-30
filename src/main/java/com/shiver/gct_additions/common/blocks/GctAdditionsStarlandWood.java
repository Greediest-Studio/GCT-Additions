package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.DoubleElvenSlab;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.ElvenFence;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.ElvenFenceGate;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.ElvenLog;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.ElvenPlank;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.ElvenSlab;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.ElvenStairs;
import com.shiver.gct_additions.common.world.structure.StarlandTrees;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockVine;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

import static com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.woodBlock;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class GctAdditionsStarlandWood {
    private GctAdditionsStarlandWood() {}

    public enum Species {
        ASTRIPE("astripe", false),
        MOONSTRAIN("moonstrain", false),
        LIDUES("lidues", true),
        FADED_LIDUES("faded_lidues", true);

        public final Block log;
        public final Block leaves;
        public final Block sapling;
        public final Block plank;
        public final BlockVine vine;
        private final ElvenSlab slab;
        private final ElvenSlab doubleSlab;
        private final Block stairs;
        private final Block fence;
        private final Block fenceGate;
        private final Block[] itemBlocks;

        Species(String name, boolean hasVines) {
            log = new ElvenLog(name + "_log").setRegistryName(Tags.MOD_ID, name + "_log");
            sapling = configure(new StarlandSapling(this), name + "_sapling");
            leaves = new StarlandLeaves(name + "_leaves", sapling).setRegistryName(Tags.MOD_ID, name + "_leaves");
            plank = woodBlock(new ElvenPlank(), name + "_plank");
            slab = woodBlock(new ElvenSlab(), name + "_slab");
            doubleSlab = woodBlock(new DoubleElvenSlab(slab), name + "_slab_double");
            doubleSlab.setCreativeTab(null);
            stairs = woodBlock(new ElvenStairs(plank.getDefaultState()), name + "_stairs");
            fence = woodBlock(new ElvenFence(), name + "_fence");
            fenceGate = woodBlock(new ElvenFenceGate(), name + "_fence_gate");
            vine = hasVines ? configure(new StarlandVine(leaves), name + "_vine") : null;
            itemBlocks = hasVines ? new Block[] {log, leaves, sapling, plank, stairs, fence, fenceGate, vine}
                    : new Block[] {log, leaves, sapling, plank, stairs, fence, fenceGate};
        }
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        for (Species wood : Species.values()) {
            event.getRegistry().registerAll(wood.itemBlocks);
            event.getRegistry().registerAll(wood.slab, wood.doubleSlab);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Species wood : Species.values()) {
            for (Block block : wood.itemBlocks) {
                event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
            }
            event.getRegistry().register(new ItemSlab(wood.slab, wood.slab, wood.doubleSlab)
                    .setRegistryName(wood.slab.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Species wood : Species.values()) {
            for (Block block : wood.itemBlocks) {
                GctAdditionsModels.block(block);
            }
            GctAdditionsModels.block(wood.slab);
        }
    }

    public static void registerOreDictionary() {
        for (Species wood : Species.values()) {
            registerVariants("logWood", wood.log);
            registerVariants("treeLeaves", wood.leaves);
            registerVariants("treeSapling", wood.sapling);
            OreDictionary.registerOre("plankWood", wood.plank);
            OreDictionary.registerOre("slabWood", wood.slab);
            OreDictionary.registerOre("stairWood", wood.stairs);
            OreDictionary.registerOre("fenceWood", wood.fence);
            OreDictionary.registerOre("fenceGateWood", wood.fenceGate);
            if (wood.vine != null) {
                registerVariants("vine", wood.vine);
            }
        }
    }

    private static void registerVariants(String key, Block block) {
        OreDictionary.registerOre(key, new ItemStack(block, 1, OreDictionary.WILDCARD_VALUE));
    }

    private static <T extends Block> T configure(T block, String id) {
        block.setRegistryName(Tags.MOD_ID, id);
        block.setTranslationKey(id);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static final class StarlandLeaves extends GctAdditionsLeavesBlock {
        private final Block sapling;

        StarlandLeaves(String name, Block sapling) {
            super(name);
            this.sapling = sapling;
            setLightOpacity(1);
        }

        @Override
        protected int getSaplingDropChance(IBlockState state) {
            return 20;
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return Item.getItemFromBlock(sapling);
        }
    }

    private static final class StarlandSapling extends BlockSapling {
        private final Species species;

        StarlandSapling(Species species) {
            this.species = species;
            setSoundType(SoundType.PLANT);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return world.getBlockState(pos).getBlock().isReplaceable(world, pos)
                    && (StarlandTrees.isStarlandSoil(world.getBlockState(pos.down()))
                        || super.canPlaceBlockAt(world, pos));
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            return StarlandTrees.isStarlandSoil(world.getBlockState(pos.down())) || super.canBlockStay(world, pos, state);
        }

        @Override
        public void generateTree(World world, BlockPos pos, IBlockState state, Random random) {
            if (TerrainGen.saplingGrowTree(world, random, pos)) {
                StarlandTrees.grow(world, random, pos, species);
            }
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(STAGE, (meta & 8) >> 3);
        }

        @Override
        public void getSubBlocks(net.minecraft.creativetab.CreativeTabs tab, net.minecraft.util.NonNullList<ItemStack> items) {
            items.add(new ItemStack(this));
        }

        @Override
        public String getLocalizedName() {
            return I18n.translateToLocal(getTranslationKey() + ".name");
        }
    }

    private static final class StarlandVine extends BlockVine {
        private final Block leaves;

        StarlandVine(Block leaves) {
            this.leaves = leaves;
            setSoundType(SoundType.PLANT);
            setTickRandomly(false);
        }

        @Override
        public boolean canAttachTo(World world, BlockPos pos, EnumFacing face) {
            return world.getBlockState(pos.offset(face.getOpposite())).getBlock() == leaves
                    || super.canAttachTo(world, pos, face);
        }
    }
}
