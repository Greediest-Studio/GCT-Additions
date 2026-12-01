package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.misc.registry.GctAdditionsItems;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

public final class ElfTrade {
  private ElfTrade() {
  }

  public static void run(Entity entity, World world, int x, int y, int z) {
    if (world.isRemote) {
      return;
    }
    if (((entity instanceof EntityLivingBase) ? ((EntityLivingBase)entity).getHeldItemMainhand() : ItemStack.EMPTY)
      .getItem() == GctAdditionsItems.ELF_PASSES) {
      if (entity instanceof EntityPlayer) {
        EntityPlayer player = (EntityPlayer)entity;
        if (!player.capabilities.isCreativeMode) {
          player.inventory.clearMatchingItems(GctAdditionsItems.ELF_PASSES, -1, 1, null);
        }
        ItemStack reward = new ItemStack(GctAdditionsItems.NATURALLINE_SCRAP, 1);
        ItemHandlerHelper.giveItemToPlayer(player, reward);
      }
      messageNearbyPlayers(world, x, y, z, "<精灵>这东西真不错！");
    } else {
      messageNearbyPlayers(world, x, y, z, "<精灵>你似乎不能不劳而获呢。");
    }
  }

  private static void messageNearbyPlayers(World world, int x, int y, int z, String message) {
    for (EntityPlayer player : world.playerEntities) {
      if (player.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) <= 32.0D * 32.0D) {
        player.sendMessage(new TextComponentString(message));
      }
    }
  }
}


