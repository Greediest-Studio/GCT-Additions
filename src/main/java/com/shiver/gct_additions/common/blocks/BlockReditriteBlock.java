package com.shiver.gct_additions.common.blocks;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import java.util.Random;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.Block;
import com.shiver.gct_additions.Tags;
import net.minecraft.util.ResourceLocation;
public class BlockReditriteBlock extends Block {
    public static final Block block = new BlockReditriteBlock();

    public BlockReditriteBlock() {
    super(Material.IRON);
    this.setRegistryName(new ResourceLocation(Tags.MOD_ID, "reditrite_block"));
    this.setTranslationKey("reditrite_block");
    this.setSoundType(SoundType.METAL);
    this.setHarvestLevel("pickaxe", 4);
    this.setHardness(15.0f);
    this.setResistance(10.0f);
    this.setLightLevel(0.0f);
    this.setLightOpacity(255);
    this.setCreativeTab(GctAdditionsCreativeTab.TAB);

    }



    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return false; // Drops are handled by removedByPlayer, including the chance to transform.
    }

    public int quantityDropped(final Random random) {
    return 0;
    }

    public boolean removedByPlayer(final IBlockState state, final World world, final BlockPos pos, final EntityPlayer entity, final boolean willHarvest) {
    final boolean retval = super.removedByPlayer(state, world, pos, entity, willHarvest);
    if (!world.isRemote && retval && (entity == null || !entity.capabilities.isCreativeMode)) {
        if (world.rand.nextDouble() < 0.25D) {
            if (willHarvest) {
                EntityItem item = new EntityItem(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        new ItemStack(BlockReditriteBlock.block));
                item.setPickupDelay(10);
                world.spawnEntity(item);
            }
        } else {
            world.setBlockState(pos, BlockReditriteCobblestone.block.getDefaultState(), 3);
        }
    }
    return retval;
    }

}
