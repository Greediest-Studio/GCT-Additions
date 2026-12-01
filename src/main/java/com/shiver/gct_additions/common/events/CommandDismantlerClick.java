package com.shiver.gct_additions.common.events;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

public final class CommandDismantlerClick {
    private CommandDismantlerClick() {}

    public static void run(Entity entity, ItemStack itemstack, World world, int x, int y, int z) {
        if (world.isRemote || !(entity instanceof EntityPlayer) || !entity.canUseCommand(2, "setblock")) return;
        EntityPlayer player = (EntityPlayer) entity;
        BlockPos pos = new BlockPos(x, y, z);
        Block block = world.getBlockState(pos).getBlock();
        if (block != Blocks.COMMAND_BLOCK && block != Blocks.REPEATING_COMMAND_BLOCK
                && block != Blocks.CHAIN_COMMAND_BLOCK && block != Blocks.STRUCTURE_BLOCK) {
            player.sendMessage(new TextComponentString("该方块无法拆除！"));
            return;
        }
        if (!world.destroyBlock(pos, false)) return;
        player.swingArm(EnumHand.MAIN_HAND);
        EntityItem drop = new EntityItem(world, x, y, z, new ItemStack(block));
        drop.setPickupDelay(10);
        world.spawnEntity(drop);
        if (!player.capabilities.isCreativeMode) itemstack.damageItem(1, player);
    }
}
