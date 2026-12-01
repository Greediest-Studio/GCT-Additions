package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.common.blocks.BlockAzathothiumOreComplex;
import com.shiver.gct_additions.common.blocks.BlockNyralathotepiumOreComplex;
import com.shiver.gct_additions.common.blocks.BlockShubniggurathiumOreComplex;
import com.shiver.gct_additions.common.blocks.BlockYogsothothiumOreComplex;
import com.shiver.gct_additions.misc.registry.GctAdditionsItems;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SeekAltarOnBlockRightClicked {
    private SeekAltarOnBlockRightClicked() {
    }

    public static void run(Entity entity, World world, int x, int y, int z) {
        if (world.isRemote) {
            return;
        }
        BlockPos altarPos = new BlockPos(x, y, z);
        TileEntity altar = world.getTileEntity(altarPos);
        if (altar == null || altar.getTileData().getBoolean("work")
                || !altar.getTileData().getString("recipeName").isEmpty()
                || !SeekAltarUpdateTick.hasSeekFinders(world, altarPos)) {
            return;
        }

        Block blockAbove = world.getBlockState(altarPos.up()).getBlock();
        String recipeName = getOreRecipe(blockAbove);
        if (recipeName == null && isHolding(entity, GctAdditionsItems.SOUL_STEALER_SCROLL)) {
            recipeName = "zjarugoth_summon";
            if (entity instanceof EntityPlayer && !((EntityPlayer) entity).capabilities.isCreativeMode) {
                ((EntityPlayer) entity).getHeldItemMainhand().shrink(1);
            }
        }

        if (recipeName != null) {
            altar.getTileData().setBoolean("active", true);
            altar.getTileData().setBoolean("work", true);
            altar.getTileData().setDouble("timer", 0.0D);
            altar.getTileData().setString("recipeName", recipeName);
            altar.markDirty();
            world.notifyBlockUpdate(altarPos, world.getBlockState(altarPos), world.getBlockState(altarPos), 3);
        }
    }

    private static String getOreRecipe(Block block) {
        if (block == BlockAzathothiumOreComplex.block) {
            return "azathothium_ore";
        }
        if (block == BlockNyralathotepiumOreComplex.block) {
            return "nyarlathotepium_ore";
        }
        if (block == BlockYogsothothiumOreComplex.block) {
            return "yogsothothium_ore";
        }
        if (block == BlockShubniggurathiumOreComplex.block) {
            return "shubniggurathium_ore";
        }
        return null;
    }

    private static boolean isHolding(Entity entity, Item item) {
        ItemStack stack = entity instanceof EntityLivingBase
                ? ((EntityLivingBase) entity).getHeldItemMainhand()
                : ItemStack.EMPTY;
        return stack.getItem() == item;
    }
}
