package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmEnergyExtractor;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmMachine;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The blocks contain only material geometry; all energy/item rendering uses their synchronized tiles. */
public final class FarRealmMachines {
    public static final Block ENERGY_EXTRACTOR = new Machine("far_realm_energy_extractor", true);
    public static final Block CONVERTER = new Machine("far_realm_converter", false);
    private FarRealmMachines() {}

    public static void registerBlocks(RegistryEvent.Register<Block> event) { event.getRegistry().registerAll(ENERGY_EXTRACTOR, CONVERTER); }
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new ItemBlock(ENERGY_EXTRACTOR).setRegistryName(ENERGY_EXTRACTOR.getRegistryName()));
        event.getRegistry().register(new ItemBlock(CONVERTER).setRegistryName(CONVERTER.getRegistryName()));
    }
    @SideOnly(Side.CLIENT)
    public static void registerModels() { GctAdditionsModels.block(ENERGY_EXTRACTOR); GctAdditionsModels.block(CONVERTER); }

    private static final class Machine extends Block {
        private final boolean extractor;
        private Machine(String name, boolean extractor) {
            super(Material.ROCK);
            this.extractor = extractor;
            setRegistryName(Tags.MOD_ID, name); setTranslationKey(name); setCreativeTab(GctAdditionsCreativeTab.TAB);
            setSoundType(SoundType.STONE); setHardness(3.5F); setResistance(15); setHarvestLevel("pickaxe", 1); setLightOpacity(0);
        }
        @Override public boolean hasTileEntity(IBlockState state) { return true; }
        @Override public TileEntity createTileEntity(World world, IBlockState state) {
            return extractor ? new TileEntityFarRealmEnergyExtractor() : new TileEntityFarRealmConverter();
        }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
        @Override public boolean isFullCube(IBlockState state) { return false; }
        @Override public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) { return false; }
        @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
            return BlockFaceShape.UNDEFINED;
        }
        @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return new AxisAlignedBB(0.0625D, 0, 0.0625D, 0.9375D, extractor ? 1.1875D : 0.875D, 0.9375D);
        }
        @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                EnumHand hand, EnumFacing face, float hitX, float hitY, float hitZ) {
            if (world.isRemote) return true;
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntityFarRealmConverter && ((TileEntityFarRealmConverter) tile).interact(player, hand)) return true;
            if (tile instanceof TileEntityFarRealmMachine) {
                TileEntityFarRealmMachine machine = (TileEntityFarRealmMachine) tile;
                player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.far_realm.energy",
                        machine.getEnergyStored(), machine.getMaxEnergyStored()), true);
            }
            return true;
        }
        @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
            TileEntity tile = world.getTileEntity(pos);
            if (!world.isRemote && tile instanceof TileEntityFarRealmConverter) {
                ItemStack displayed = ((TileEntityFarRealmConverter) tile).takeDisplayedItem();
                if (!displayed.isEmpty()) spawnAsEntity(world, pos, displayed);
            }
            super.breakBlock(world, pos, state);
        }
    }
}
