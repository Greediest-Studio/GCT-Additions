package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmEnergyReceiver;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmEnergyTransmitter;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmRelay;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import com.shiver.gct_additions.misc.registry.GctAdditionsAddonItems;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class FarRealmEnergyNetwork {
    public static final Block TRANSMITTER = new Port("far_realm_energy_transmitter", true);
    public static final Block RECEIVER = new Port("far_realm_energy_receiver", false);
    public static final Block RELAY = new Relay();
    private static final String SELECTION = "FarRealmTransmitterSelection";
    private static final String MESSAGE = "message.gct_additions.far_realm.link.";

    private FarRealmEnergyNetwork() {}

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(TRANSMITTER, RECEIVER, RELAY);
    }

    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : new Block[]{TRANSMITTER, RECEIVER, RELAY}) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        GctAdditionsModels.block(TRANSMITTER);
        GctAdditionsModels.block(RECEIVER);
        GctAdditionsModels.block(RELAY);
    }

    public static Vec3d socket(BlockPos pos, EnumFacing facing) {
        return new Vec3d(pos).add(0.5, 0.5, 0.5).subtract(new Vec3d(facing.getDirectionVec()).scale(0.375));
    }

    public static void scheduleSupportCheck(TileEntity port, Block block) {
        World world = port.getWorld();
        if (world != null && !world.isRemote) world.scheduleUpdate(port.getPos(), block, 1);
    }

    private static abstract class NetworkBlock extends Block {
        NetworkBlock(Material material, String name) {
            super(material);
            setRegistryName(Tags.MOD_ID, name);
            setTranslationKey(name);
            setCreativeTab(GctAdditionsCreativeTab.TAB);
            setSoundType(SoundType.METAL);
            setHardness(2);
            setResistance(10);
            setLightOpacity(0);
        }

        @Override public boolean hasTileEntity(IBlockState state) { return true; }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
        @Override public boolean isFullCube(IBlockState state) { return false; }
        @Override public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) { return false; }
        @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
            return BlockFaceShape.UNDEFINED;
        }
    }

    private static final class Port extends NetworkBlock {
        private final boolean transmitter;
        private static final AxisAlignedBB[] BOX = {
            new AxisAlignedBB(.375, .875, .375, .625, 1, .625),
            new AxisAlignedBB(.375, 0, .375, .625, .125, .625),
            new AxisAlignedBB(.375, .375, .875, .625, .625, 1),
            new AxisAlignedBB(.375, .375, 0, .625, .625, .125),
            new AxisAlignedBB(.875, .375, .375, 1, .625, .625),
            new AxisAlignedBB(0, .375, .375, .125, .625, .625)
        };

        Port(String name, boolean transmitter) {
            super(Material.CIRCUITS, name);
            this.transmitter = transmitter;
            setDefaultState(blockState.getBaseState().withProperty(BlockDirectional.FACING, EnumFacing.NORTH));
        }

        @Override public TileEntity createTileEntity(World world, IBlockState state) {
            return transmitter ? new TileEntityFarRealmEnergyTransmitter() : new TileEntityFarRealmEnergyReceiver();
        }

        @Override protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, BlockDirectional.FACING);
        }

        @Override public int getMetaFromState(IBlockState state) { return state.getValue(BlockDirectional.FACING).getIndex(); }
        @Override public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(BlockDirectional.FACING, EnumFacing.byIndex(meta));
        }
        @Override public IBlockState withRotation(IBlockState state, Rotation rotation) {
            return state.withProperty(BlockDirectional.FACING, rotation.rotate(state.getValue(BlockDirectional.FACING)));
        }
        @Override public IBlockState withMirror(IBlockState state, Mirror mirror) {
            return withRotation(state, mirror.toRotation(state.getValue(BlockDirectional.FACING)));
        }
        @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return BOX[state.getValue(BlockDirectional.FACING).getIndex()];
        }
        @Override public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float hitX,
                float hitY, float hitZ, int meta, EntityLivingBase placer) {
            return getDefaultState().withProperty(BlockDirectional.FACING, side);
        }

        @Override public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
            BlockPos host = pos.offset(side.getOpposite());
            return world.isBlockLoaded(host) && supports(world, host);
        }

        private boolean supports(World world, BlockPos host) {
            Material material = world.getBlockState(host).getMaterial();
            return !world.isAirBlock(host) && !material.isLiquid() && material.blocksMovement();
        }

        @Override public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from) {
            if (!world.isRemote) checkSupport(world, pos, state);
        }
        @Override public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            checkSupport(world, pos, state);
        }
        private void checkSupport(World world, BlockPos pos, IBlockState state) {
            BlockPos host = pos.offset(state.getValue(BlockDirectional.FACING).getOpposite());
            if (!world.isBlockLoaded(host)) {
                world.scheduleUpdate(pos, this, 20);
            } else if (!supports(world, host)) {
                world.destroyBlock(pos, true);
            }
        }

        @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                EnumHand hand, EnumFacing face, float x, float y, float z) {
            ItemStack wand = player.getHeldItem(hand);
            if (wand.getItem() != GctAdditionsAddonItems.ABYSS_WAND) return false;
            if (world.isRemote) return true;
            if (transmitter) {
                select(world, pos, wand, player, null);
            } else {
                bind(world, pos, wand, player);
            }
            return true;
        }
    }

    private static void select(World world, BlockPos pos, ItemStack wand, EntityPlayer player, EnumFacing outlet) {
        NBTTagCompound selection = new NBTTagCompound();
        selection.setInteger("Dimension", world.provider.getDimension());
        selection.setLong("Pos", pos.toLong());
        if (outlet != null) selection.setInteger("Outlet", outlet.getIndex());
        wand.setTagInfo(SELECTION, selection);
        String key = outlet == null ? MESSAGE + "selected" : "message.gct_additions.far_realm.relay.selected";
        player.sendStatusMessage(new TextComponentTranslation(key, world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ()), true);
    }
    private static void bind(World world, BlockPos receiver, ItemStack wand, EntityPlayer player) {
        NBTTagCompound selection = wand.getSubCompound(SELECTION);
        if (selection == null || !selection.hasKey("Dimension", Constants.NBT.TAG_INT)
                || !selection.hasKey("Pos", Constants.NBT.TAG_LONG)) {
            player.sendStatusMessage(new TextComponentTranslation(MESSAGE + "select_first"), true);
            return;
        }
        int dimension = selection.getInteger("Dimension");
        World sourceWorld = dimension == world.provider.getDimension() ? world : DimensionManager.getWorld(dimension);
        if (sourceWorld == null) {
            player.sendStatusMessage(new TextComponentTranslation(MESSAGE + "world_unavailable"), true);
            return;
        }
        BlockPos sourcePos = BlockPos.fromLong(selection.getLong("Pos"));
        TileEntity tile = sourceWorld.getTileEntity(sourcePos);
        boolean bound = false;
        if (selection.hasKey("Outlet", Constants.NBT.TAG_INT)) {
            int slot = selection.getInteger("Outlet");
            bound = slot >= 0 && slot < 6 && tile instanceof TileEntityFarRealmRelay && !tile.isInvalid()
                    && ((TileEntityFarRealmRelay) tile).bindTransmitter(EnumFacing.byIndex(slot), world.provider.getDimension(), receiver);
        } else if (tile instanceof TileEntityFarRealmEnergyTransmitter && !tile.isInvalid()) {
            ((TileEntityFarRealmEnergyTransmitter) tile).bind(world.provider.getDimension(), receiver);
            bound = true;
        }
        if (bound) {
            player.sendStatusMessage(new TextComponentTranslation(MESSAGE + "bound", world.provider.getDimension(),
                    receiver.getX(), receiver.getY(), receiver.getZ()), true);
        } else {
            player.sendStatusMessage(new TextComponentTranslation(MESSAGE + "source_missing"), true);
        }
        wand.removeSubCompound(SELECTION);
    }

    private static final class Relay extends NetworkBlock {
        Relay() {
            super(Material.IRON, "far_realm_relay");
            setHarvestLevel("pickaxe", 1);
        }

        @Override public TileEntity createTileEntity(World world, IBlockState state) { return new TileEntityFarRealmRelay(); }
        @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                EnumHand hand, EnumFacing face, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            boolean transmitter = !held.isEmpty() && held.getItem() == Item.getItemFromBlock(TRANSMITTER);
            if (!held.isEmpty() && (held.getItem() == Item.getItemFromBlock(RECEIVER) || transmitter && player.isSneaking())) return false;
            if (world.isRemote) return true;
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof TileEntityFarRealmRelay)) return false;
            TileEntityFarRealmRelay relay = (TileEntityFarRealmRelay) tile;
            String status;
            if (transmitter) {
                if (relay.getTransmitter(face).isEmpty()) {
                    relay.insertTransmitter(face, held, false);
                    if (!player.capabilities.isCreativeMode) held.shrink(1);
                    status = "installed";
                } else status = "occupied";
            } else if (held.getItem() == GctAdditionsAddonItems.ABYSS_WAND) {
                if (!relay.getTransmitter(face).isEmpty()) {
                    select(world, pos, held, player, face);
                    return true;
                }
                status = "empty";
            } else if (held.isEmpty() && player.isSneaking()) {
                ItemStack removed = relay.removeTransmitter(face, false);
                status = removed.isEmpty() ? "empty" : "removed";
                if (!removed.isEmpty()) player.setHeldItem(hand, removed);
            } else {
                player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.far_realm.energy",
                        relay.getEnergyStored(), relay.getMaxEnergyStored()), true);
                return true;
            }
            player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.far_realm.relay." + status), true);
            return true;
        }
        @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
            TileEntity tile = world.getTileEntity(pos);
            if (!world.isRemote && tile instanceof TileEntityFarRealmRelay) {
                TileEntityFarRealmRelay relay = (TileEntityFarRealmRelay) tile;
                for (EnumFacing face : EnumFacing.VALUES) {
                    ItemStack removed = relay.removeTransmitter(face, false);
                    if (!removed.isEmpty()) spawnAsEntity(world, pos, removed);
                }
            }
            super.breakBlock(world, pos, state);
        }
    }
}
