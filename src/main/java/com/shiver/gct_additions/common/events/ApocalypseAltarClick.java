package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.misc.registry.GctAdditionsItems;

import com.shiver.gct_additions.common.entity.EntityApocalypseCube;
import com.shiver.gct_additions.common.entity.EntityApocalypseKnight;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class ApocalypseAltarClick {
  private ApocalypseAltarClick() {
  }

  public static void run(Entity entity, World world, int x, int y, int z) {
    if (world.isRemote) return;
    if (((entity instanceof EntityLivingBase) ? ((EntityLivingBase)entity).getHeldItemMainhand() : ItemStack.EMPTY)
      .getItem() == GctAdditionsItems.APOCALYPSE_RUIN) {
      if (entity instanceof EntityPlayer && !((EntityPlayer)entity).capabilities.isCreativeMode)
        ((EntityPlayer)entity).getHeldItemMainhand().shrink(1);
      if (!world.isRemote) {
        EntityApocalypseCube.ApocalypseCubeEntity cube = new EntityApocalypseCube.ApocalypseCubeEntity(world);
        cube.setLocationAndAngles(x + 0.5D, y + 4.0D, z + 0.5D, entity.rotationYaw, 0.0F);
        world.spawnEntity(cube);

        EntityApocalypseKnight.ApocalypseKnightEntity knight = new EntityApocalypseKnight.ApocalypseKnightEntity(world);
        knight.setLocationAndAngles(x + 0.5D, y + 4.0D, z + 0.5D, entity.rotationYaw, 0.0F);
        world.spawnEntity(knight);
        knight.startRiding(cube, true);
      }
    }
  }
}

