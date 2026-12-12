package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.IBlockAccess;

public final class BlockArcaneBomb extends Block {
    public static final PropertyBool ARMED = PropertyBool.create("armed");
    public static final BlockArcaneBomb block = new BlockArcaneBomb();

    private BlockArcaneBomb() {
        super(Material.IRON);
        setRegistryName(Tags.MOD_ID, "arcane_bomb");
        setTranslationKey("arcane_bomb");
        setCreativeTab(GctAdditionsCreativeTab.TAB);
        setDefaultState(blockState.getBaseState().withProperty(ARMED, false));
        setSoundType(SoundType.METAL);
        setHardness(5.0F);
        setResistance(1200.0F);
        setHarvestLevel("pickaxe", 1);
        setLightOpacity(0);
    }

    @Override
    protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, ARMED); }
    @Override
    public int getMetaFromState(IBlockState state) { return state.getValue(ARMED) ? 1 : 0; }
    @Override
    public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(ARMED, (meta & 1) != 0); }
    @Override
    public boolean hasTileEntity(IBlockState state) { return true; }
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) { return new TileEntityArcaneBomb(); }

    @Override
    public boolean isOpaqueCube(IBlockState state) { return false; }

    @Override
    public boolean isFullCube(IBlockState state) { return false; }

    @Override
    public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity tile = world.getTileEntity(pos);
        if (state.getValue(ARMED) || !(tile instanceof TileEntityArcaneBomb)) return true;
        TileEntityArcaneBomb bomb = (TileEntityArcaneBomb) tile;
        if (bomb.isArmed()) return true;
        if (!bomb.getEnergies().isBalanced()) {
            bomb.getEnergies().clear();
            bomb.energyChanged();
            player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.arcane_bomb.unbalanced"), true);
        } else if (world instanceof WorldServer) {
            ArcaneDetonationData.start((WorldServer) world, pos);
            player.sendStatusMessage(new TextComponentTranslation("message.gct_additions.arcane_bomb.armed"), true);
        }
        return true;
    }
}
