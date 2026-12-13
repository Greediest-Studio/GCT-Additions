package com.shiver.gct_additions.common.blocks;

import com.google.common.base.Optional;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsFluidModels;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import com.shiver.gct_additions.misc.registry.GctAdditionsFluidRegistry;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Permanent materials left by a local arcane detonation. They do not spread on their own. */
public final class ArcanePlagueBlocks {
    public static final Block WARPRACK = named("plagued_warprack", new PlagueSurface(Material.ROCK, MapColor.PURPLE,
            SoundType.STONE, 15.0F, 4000.0F, "pickaxe", 10, 0.13F));
    public static final Block BOG_CRUST = named("plagued_bog_crust", new PlagueSurface(Material.GROUND, MapColor.CYAN,
            SoundType.GROUND, 0.8F, 1.6F, "shovel", 0, 0.13F));
    public static final Block RIFT_SHALE = named("plagued_rift_shale", new PlagueSurface(Material.ROCK, MapColor.GRAY,
            SoundType.STONE, 2.2F, 4.4F, "pickaxe", 0, 0.13F));
    public static final Block FARSTONE = named("plagued_farstone", new PlagueSurface(Material.ROCK, MapColor.PURPLE,
            SoundType.STONE, 2.8F, 5.6F, "pickaxe", 0, 0.2F));
    public static final Block BOG_FUNGUS = named("plagued_bog_fungus", new PlaguePlant(false, false, 0.27F));
    public static final Block FLESH_BLOOM = named("plagued_flesh_bloom", new PlaguePlant(false, true, 0.2F));
    public static final Block RIFT_VINE = named("plagued_rift_vine", new PlaguePlant(true, false, 0.13F));
    public static final Block ASH = named("arcane_ash", new ArcaneAsh());
    // A magical liquid: vanilla must not treat contact as lava or submersion as water.
    private static final Material BLUEFLAME_MATERIAL = new MaterialLiquid(MapColor.CYAN);
    private static final Fluid BLUEFLAME_FLUID = GctAdditionsFluidRegistry.register(new Fluid("blueflame_lava",
            new ResourceLocation(Tags.MOD_ID, "blocks/blueflame_lava_still"),
            new ResourceLocation(Tags.MOD_ID, "blocks/blueflame_lava_flow"))
            .setLuminosity(12).setDensity(3000).setViscosity(6000).setTemperature(300));
    public static final Block BLUEFLAME_LAVA = named("blueflame_lava", new BlueflameLava());
    public static final WarpedRuinMasonry.Family WARPED =
            new WarpedRuinMasonry.Family("plagued_warped_stone", MapColor.PURPLE, 3.5F);
    public static final WarpedRuinMasonry.Family RIFT =
            new WarpedRuinMasonry.Family("plagued_rift_shale", MapColor.CYAN, 2.8F);

    private static final Block[] BLOCKS = { WARPRACK, BOG_CRUST, RIFT_SHALE, FARSTONE,
            BOG_FUNGUS, FLESH_BLOOM, RIFT_VINE, ASH, BLUEFLAME_LAVA };
    private static final Map<Block, Block> CONVERSIONS = createConversions();

    private ArcanePlagueBlocks() {}

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(BLOCKS);
        WARPED.registerBlocks(event);
        RIFT.registerBlocks(event);
        FluidRegistry.addBucketForFluid(BLUEFLAME_FLUID);
    }

    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : BLOCKS) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
        WARPED.registerItems(event);
        RIFT.registerItems(event);
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        for (Block block : BLOCKS) {
            if (block == BLUEFLAME_LAVA) {
                GctAdditionsFluidModels.register(block, Item.getItemFromBlock(block), "blueflame_lava");
            } else {
                GctAdditionsModels.block(block);
            }
        }
        WARPED.registerModels();
        RIFT.registerModels();
    }

    public static IBlockState convert(IBlockState original) {
        Block replacement = CONVERSIONS.get(original.getBlock());
        if (replacement == null) {
            return original;
        }
        IBlockState result = replacement.getDefaultState();
        for (IProperty<?> target : result.getPropertyKeys()) {
            IProperty<?> source = original.getBlock().getBlockState().getProperty(target.getName());
            if (source != null) {
                result = copyProperty(result, target, original, source);
            }
        }
        return result;
    }

    public static boolean isConvertible(Block block) {
        return CONVERSIONS.containsKey(block);
    }

    /** The same immutable mapping used by the detonation and item conversion recipes. */
    public static Map<Block, Block> getConversions() {
        return Collections.unmodifiableMap(CONVERSIONS);
    }

    public static boolean isPlagued(Block block) {
        return block == ASH || CONVERSIONS.containsValue(block) || PlagueLandscapeBlocks.isLandscape(block);
    }

    private static <T extends Comparable<T>, S extends Comparable<S>> IBlockState copyProperty(
            IBlockState targetState, IProperty<T> target, IBlockState sourceState, IProperty<S> source) {
        Optional<T> parsed = target.parseValue(source.getName(sourceState.getValue(source)));
        return parsed.isPresent() ? targetState.withProperty(target, parsed.get()) : targetState;
    }

    private static Map<Block, Block> createConversions() {
        Map<Block, Block> conversions = new IdentityHashMap<>();
        conversions.put(BlockWarprack.block, WARPRACK);
        conversions.put(WarpedRuinBlocks.BOG_CRUST, BOG_CRUST);
        conversions.put(WarpedRuinBlocks.RIFT_SHALE, RIFT_SHALE);
        conversions.put(WarpedRuinBlocks.FARSTONE, FARSTONE);
        conversions.put(WarpedRuinBlocks.BOG_FUNGUS, BOG_FUNGUS);
        conversions.put(WarpedRuinBlocks.FLESH_BLOOM, FLESH_BLOOM);
        conversions.put(WarpedRuinBlocks.RIFT_VINE, RIFT_VINE);
        conversions.put(BlockAbyssLiquid.block, BLUEFLAME_LAVA);
        addFamily(conversions, WarpedRuinMasonry.WARPED, WARPED);
        addFamily(conversions, WarpedRuinMasonry.RIFT, RIFT);
        return conversions;
    }

    private static void addFamily(Map<Block, Block> conversions, WarpedRuinMasonry.Family original,
            WarpedRuinMasonry.Family plagued) {
        Block[] before = { original.bricks, original.cracked, original.mossy, original.chiseled, original.pillar,
                original.stairs, original.slab, original.doubleSlab, original.wall };
        Block[] after = { plagued.bricks, plagued.cracked, plagued.mossy, plagued.chiseled, plagued.pillar,
                plagued.stairs, plagued.slab, plagued.doubleSlab, plagued.wall };
        for (int i = 0; i < before.length; i++) {
            conversions.put(before[i], after[i]);
        }
    }

    private static <T extends Block> T named(String name, T block) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(name);
        block.setCreativeTab(GctAdditionsCreativeTab.TAB);
        return block;
    }

    private static final class PlagueSurface extends Block {
        private PlagueSurface(Material material, MapColor color, SoundType sound, float hardness, float resistance,
                String tool, int harvestLevel, float light) {
            super(material, color);
            setSoundType(sound);
            setHardness(hardness);
            setResistance(resistance);
            setHarvestLevel(tool, harvestLevel);
            setLightLevel(light);
        }
    }

    private static final class PlaguePlant extends BlockBush {
        private static final AxisAlignedBB GROUND_BOUNDS = new AxisAlignedBB(0.125D, 0.0D, 0.125D, 0.875D, 0.9375D, 0.875D);
        private static final AxisAlignedBB VINE_BOUNDS = new AxisAlignedBB(0.1875D, 0.0D, 0.1875D, 0.8125D, 1.0D, 0.8125D);
        private final boolean hanging;
        private final boolean growsOnFarstone;

        private PlaguePlant(boolean hanging, boolean growsOnFarstone, float light) {
            this.hanging = hanging;
            this.growsOnFarstone = growsOnFarstone;
            setSoundType(SoundType.PLANT);
            setLightLevel(light);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return world.getBlockState(pos).getBlock().isReplaceable(world, pos) && canBlockStay(world, pos, getDefaultState());
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            if (hanging) {
                IBlockState ceiling = world.getBlockState(pos.up());
                return ceiling.getBlock() == RIFT_VINE || ceiling.getBlock() == WarpedRuinBlocks.RIFT_VINE
                        || ceiling.getMaterial() == Material.ROCK && ceiling.isSideSolid(world, pos.up(), EnumFacing.DOWN);
            }
            Block soil = world.getBlockState(pos.down()).getBlock();
            return soil == BOG_CRUST || soil == WarpedRuinBlocks.BOG_CRUST
                    || growsOnFarstone && (soil == FARSTONE || soil == WarpedRuinBlocks.FARSTONE);
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return hanging ? VINE_BOUNDS : GROUND_BOUNDS;
        }
    }

    private static final class ArcaneAsh extends Block {
        private static final AxisAlignedBB BOUNDS = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.0625D, 1.0D);

        private ArcaneAsh() {
            super(Material.GROUND, MapColor.GRAY);
            setSoundType(SoundType.SAND);
            setHardness(0.1F);
            setHarvestLevel("shovel", 0);
            setLightOpacity(0);
        }

        @Override
        public boolean isFullCube(IBlockState state) { return false; }

        @Override
        public boolean isOpaqueCube(IBlockState state) { return false; }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return BOUNDS; }

        @Override
        @Nullable
        public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return BOUNDS; }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing facing) {
            return BlockFaceShape.UNDEFINED;
        }

        @Override
        public boolean isReplaceable(IBlockAccess world, BlockPos pos) { return true; }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return world.isSideSolid(pos.down(), EnumFacing.UP) && super.canPlaceBlockAt(world, pos);
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            if (!world.isRemote && !world.isSideSolid(pos.down(), EnumFacing.UP)) {
                world.setBlockToAir(pos);
            }
        }

        @Override
        public EnumPushReaction getPushReaction(IBlockState state) { return EnumPushReaction.DESTROY; }
    }

    private static final class BlueflameLava extends BlockFluidClassic {
        private BlueflameLava() {
            super(BLUEFLAME_FLUID, BLUEFLAME_MATERIAL);
            setLightLevel(0.8F);
            setTickRate(30);
            setLightOpacity(0);
        }

        @Override
        public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
            if (!world.isRemote && entity instanceof EntityLivingBase) {
                ((EntityLivingBase) entity).addPotionEffect(new PotionEffect(PotionBluefire.potion, 100, 0, false, false));
            }
        }

        @Override
        @Nullable
        public Boolean isEntityInsideMaterial(IBlockAccess world, BlockPos pos, IBlockState state,
                Entity entity, double yToTest, Material material, boolean testingHead) {
            if (material != Material.WATER) {
                return super.isEntityInsideMaterial(world, pos, state, entity, yToTest, material, testingHead);
            }
            // Opt into vanilla's body movement/current path, which aggregates
            // the inherited flow vectors once per entity. Head checks stay
            // separate so this magical liquid does not introduce drowning.
            return !testingHead && entity.getEntityBoundingBox().intersects(new AxisAlignedBB(
                    pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0D,
                    pos.getY() + getFilledPercentage(world, pos), pos.getZ() + 1.0D));
        }

        @Override
        public boolean canDisplace(IBlockAccess world, BlockPos pos) {
            return !world.getBlockState(pos).getMaterial().isLiquid() && super.canDisplace(world, pos);
        }

        @Override
        public boolean displaceIfPossible(World world, BlockPos pos) {
            return !world.getBlockState(pos).getMaterial().isLiquid() && super.displaceIfPossible(world, pos);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public BlockRenderLayer getRenderLayer() { return BlockRenderLayer.TRANSLUCENT; }
    }
}
