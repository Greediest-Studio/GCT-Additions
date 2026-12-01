
package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.misc.registry.GctAdditionsItems;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import net.minecraft.entity.Entity;
public final class SenterianLockUnlock
{
    private SenterianLockUnlock() {
    }
    
    public static void run(Entity entity, World world, int x, int y, int z) {
        if (world.isRemote) return;
        if (((entity instanceof EntityLivingBase) ? ((EntityLivingBase)entity).getHeldItemMainhand() : ItemStack.EMPTY).getItem() == GctAdditionsItems.SENTERIAN_KEY) {
            if (entity instanceof EntityPlayer && !((EntityPlayer)entity).capabilities.isCreativeMode) {
                ((EntityPlayer)entity).getHeldItemMainhand().shrink(1);
            }
            world.setBlockToAir(new BlockPos(x, y, z));
            SoundEvent sound = SoundEvent.REGISTRY.getObject(new ResourceLocation("block.fence_gate.open"));
            if (sound != null) world.playSound(null, x, y, z, sound, SoundCategory.NEUTRAL, 1.0F, 1.0F);
        }
    }
}


