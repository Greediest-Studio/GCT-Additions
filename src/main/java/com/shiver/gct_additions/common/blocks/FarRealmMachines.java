package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmEnergyExtractor;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmMachine;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmPortalDiffuser;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import com.shiver.gct_additions.misc.registry.GctAdditionsAddonItems;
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
    private enum Kind { EXTRACTOR, CONVERTER, DIFFUSER }
    public static final Block ENERGY_EXTRACTOR = new Machine("far_realm_energy_extractor", Kind.EXTRACTOR);
    public static final Block CONVERTER = new Machine("far_realm_converter", Kind.CONVERTER);
    public static final Block PORTAL_DIFFUSER = new Machine("far_realm_portal_diffuser", Kind.DIFFUSER);
    private FarRealmMachines() {}

    public static void registerBlocks(RegistryEvent.Register<Block> event) { event.getRegistry().registerAll(ENERGY_EXTRACTOR, CONVERTER, PORTAL_DIFFUSER); }
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new ItemBlock(ENERGY_EXTRACTOR).setRegistryName(ENERGY_EXTRACTOR.getRegistryName()));
        event.getRegistry().register(new ItemBlock(CONVERTER).setRegistryName(CONVERTER.getRegistryName()));
        event.getRegistry().register(new ItemBlock(PORTAL_DIFFUSER).setRegistryName(PORTAL_DIFFUSER.getRegistryName()));
    }
    @SideOnly(Side.CLIENT)
    public static void registerModels() { GctAdditionsModels.block(ENERGY_EXTRACTOR); GctAdditionsModels.block(CONVERTER); GctAdditionsModels.block(PORTAL_DIFFUSER); }

    private static final class Machine extends Block {
        private final Kind kind;
        private Machine(String name, Kind kind) {
            super(Material.ROCK);
            this.kind = kind;
            setRegistryName(Tags.MOD_ID, name); setTranslationKey(name); setCreativeTab(GctAdditionsCreativeTab.TAB);
            setSoundType(SoundType.STONE); setHardness(3.5F); setResistance(15); setHarvestLevel("pickaxe", 1); setLightOpacity(0);
        }
        @Override public boolean hasTileEntity(IBlockState state) { return true; }
        @Override public TileEntity createTileEntity(World world, IBlockState state) {
            switch (kind) {
                case EXTRACTOR: return new TileEntityFarRealmEnergyExtractor();
                case DIFFUSER: return new TileEntityFarRealmPortalDiffuser();
                default: return new TileEntityFarRealmConverter();
            }
        }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
        @Override public boolean isFullCube(IBlockState state) { return false; }
        @Override public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) { return false; }
        @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
            return BlockFaceShape.UNDEFINED;
        }
        @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return new AxisAlignedBB(0.0625D, 0, 0.0625D, 0.9375D, kind == Kind.CONVERTER ? 0.875D : 1.1875D, 0.9375D);
        }
        @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                EnumHand hand, EnumFacing face, float hitX, float hitY, float hitZ) {
            Item held = player.getHeldItem(hand).getItem();
            if (held == Item.getItemFromBlock(FarRealmEnergyNetwork.TRANSMITTER)
                    || held == Item.getItemFromBlock(FarRealmEnergyNetwork.RECEIVER)) return false;
            if (world.isRemote) return true;
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntityFarRealmConverter && ((TileEntityFarRealmConverter) tile).interact(player, hand)) return true;
            if (tile instanceof TileEntityFarRealmPortalDiffuser
                    && (player.getHeldItemMainhand().getItem() == GctAdditionsAddonItems.ABYSS_WAND
                        || player.getHeldItemOffhand().getItem() == GctAdditionsAddonItems.ABYSS_WAND)) {
                TileEntityFarRealmPortalDiffuser diffuser = (TileEntityFarRealmPortalDiffuser) tile;
                if (diffuser.getEnergyStored() <= TileEntityFarRealmPortalDiffuser.COST) {
                    player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.diffuser.insufficient",
                            TileEntityFarRealmPortalDiffuser.COST, diffuser.getEnergyStored()), true);
                } else if (!diffuser.startPulse()) {
                    player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.diffuser.not_ready"), true);
                }
                return true;
            }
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
