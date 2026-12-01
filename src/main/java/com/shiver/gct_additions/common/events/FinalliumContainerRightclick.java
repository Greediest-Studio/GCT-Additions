
package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.common.blocks.BlockFinalliumContainerActive;
import com.shiver.gct_additions.misc.registry.GctAdditionsItems;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import net.minecraft.entity.Entity;
public final class FinalliumContainerRightclick
{
    private FinalliumContainerRightclick() {
    }
    
    public static void run(Entity entity, World world, int x, int y, int z) {
        if (world.isRemote) return;
        if (((entity instanceof EntityLivingBase) ? ((EntityLivingBase)entity).getHeldItemMainhand() : ItemStack.EMPTY).getItem() == GctAdditionsItems.ORDERED_CORE) {
            if (entity instanceof EntityLivingBase) {
                ((EntityLivingBase)entity).swingArm(EnumHand.MAIN_HAND);
            }
            if (entity instanceof EntityPlayer && !((EntityPlayer)entity).capabilities.isCreativeMode) {
                ((EntityPlayer)entity).getHeldItemMainhand().shrink(1);
            }
            world.setBlockState(new BlockPos(x, y, z), BlockFinalliumContainerActive.block.getDefaultState(), 3);
        }
    }
}


