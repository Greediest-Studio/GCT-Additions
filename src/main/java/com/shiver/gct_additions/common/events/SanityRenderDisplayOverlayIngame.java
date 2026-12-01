package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.misc.registry.GctAdditionsItems;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public final class SanityRenderDisplayOverlayIngame {
  private SanityRenderDisplayOverlayIngame() {
  }

  public static boolean run(Entity entity) {
    if (!(entity instanceof EntityPlayer)) return false;
    EntityPlayer player = (EntityPlayer) entity;
    for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
      if (player.inventory.getStackInSlot(slot).getItem() == GctAdditionsItems.SANITY_OBSERVER) return true;
    }
    return false;
  }
}

