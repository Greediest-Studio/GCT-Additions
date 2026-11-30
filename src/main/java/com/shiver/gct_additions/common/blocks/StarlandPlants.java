package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class StarlandPlants {
    public static final Block SHORTGRASS = plant(new Plant(), "starland_shortgrass");
    public static final BlockDoublePlant TALLGRASS = plant(new Tallgrass(), "starland_tallgrass");
    public static final Block DIFFUSA = plant(new Plant(), "diffusa");
    public static final Block METERA = plant(new Plant(), "metera");
    public static final Block LUNA_FERN = plant(new Plant(), "luna_fern");
    public static final Block CRYSTAL_TUSSOCK = plant(new Plant(BlockCrystalsand.block), "crystal_tussock");
    public static final Block DUNE_MOONFLOWER = plant(new Plant(BlockCrystalsand.block), "dune_moonflower");
    public static final Block CRYSTAL_CACTUS = plant(new CrystalCactus(), "crystal_cactus");
    private static final Block[] PLANTS = {
            SHORTGRASS, TALLGRASS, DIFFUSA, METERA, LUNA_FERN, CRYSTAL_TUSSOCK, DUNE_MOONFLOWER, CRYSTAL_CACTUS
    };

    private StarlandPlants() {}

    private static <T extends Block> T plant(T block, String id) {
        block.setRegistryName(Tags.MOD_ID, id);
        block.setTranslationKey(id);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static boolean isStarlandGrass(IBlockState state) {
        return state.getBlock() == BlockStarGrass.block || state.getBlock() == BlockLunarGrass.block;
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(PLANTS);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : PLANTS) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Block block : PLANTS) {
            GctAdditionsModels.block(block);
        }
        ModelLoader.setCustomStateMapper(TALLGRASS, new StateMap.Builder()
                .ignore(BlockDoublePlant.VARIANT, BlockDoublePlant.FACING).build());
        ModelLoader.setCustomStateMapper(CRYSTAL_CACTUS, new StateMap.Builder().ignore(BlockCactus.AGE).build());
    }

    private static final class CrystalCactus extends BlockCactus {
        CrystalCactus() {
            setHardness(0.4F);
            setSoundType(SoundType.CLOTH);
        }

        @Override
        public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction,
                IPlantable plant) {
            return direction == EnumFacing.UP && plant == this;
        }
    }

    private static final class Plant extends BlockBush {
        private final Block extraSoil;

        Plant() {
            this(null);
        }

        Plant(Block extraSoil) {
            this.extraSoil = extraSoil;
            setSoundType(SoundType.PLANT);
        }

        @Override
        protected boolean canSustainBush(IBlockState soil) {
            return supportsStarlandSoil(soil) || super.canSustainBush(soil);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return (supportsStarlandSoil(world.getBlockState(pos.down()))
                    && world.getBlockState(pos).getBlock().isReplaceable(world, pos)) || super.canPlaceBlockAt(world, pos);
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            return supportsStarlandSoil(world.getBlockState(pos.down())) || super.canBlockStay(world, pos, state);
        }

        private boolean supportsStarlandSoil(IBlockState soil) {
            return isStarlandGrass(soil) || soil.getBlock() == extraSoil;
        }
    }

    private static final class Tallgrass extends BlockDoublePlant {
        Tallgrass() {
            setSoundType(SoundType.PLANT);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return world.isAirBlock(pos) && world.isAirBlock(pos.up())
                    && (isStarlandGrass(world.getBlockState(pos.down())) || super.canPlaceBlockAt(world, pos));
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            if (state.getValue(HALF) == EnumBlockHalf.UPPER) {
                return world.getBlockState(pos.down()).getBlock() == this;
            }
            return world.getBlockState(pos.up()).getBlock() == this
                    && (isStarlandGrass(world.getBlockState(pos.down())) || super.canBlockStay(world, pos, state));
        }

        @Override
        public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                EntityLivingBase placer, ItemStack stack) {
            placeAt(world, pos, EnumPlantType.SYRINGA, 3);
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return state.getValue(HALF) == EnumBlockHalf.UPPER ? Items.AIR : Item.getItemFromBlock(this);
        }

        @Override
        public int damageDropped(IBlockState state) {
            return 0;
        }

        @Override
        public String getTranslationKey() {
            return "tile.starland_tallgrass";
        }

        @Override
        public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
            items.add(new ItemStack(this));
        }

        @Override
        public ItemStack getPickBlock(IBlockState state, RayTraceResult hit, World world, BlockPos pos, EntityPlayer player) {
            return new ItemStack(this);
        }

        @Override
        public boolean isShearable(ItemStack item, IBlockAccess world, BlockPos pos) {
            return world.getBlockState(pos).getValue(HALF) == EnumBlockHalf.LOWER;
        }

        @Override
        public List<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
            return Collections.singletonList(new ItemStack(this));
        }
    }
}
