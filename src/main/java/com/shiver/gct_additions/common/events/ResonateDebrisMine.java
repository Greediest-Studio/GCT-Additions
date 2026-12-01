package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.misc.registry.GctAdditionsItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class ResonateDebrisMine {
  private ResonateDebrisMine() {}

  // 调用方在移除方块之前使用 Forge 的栈感知挖掘判定。
  public static void run(Entity entity, World world, int x, int y, int z) {
    if (world.isRemote || !world.getGameRules().getBoolean("doTileDrops")) return;
    for (int i = 0; i < 2; i++) {
      EntityItem scrap = new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, new ItemStack(GctAdditionsItems.RESONATED_SCRAP));
      scrap.setPickupDelay(10);
      world.spawnEntity(scrap);
    }
    world.spawnEntity(new EntityXPOrb(world, x + 0.5D, y + 0.5D, z + 0.5D, 30 + world.rand.nextInt(15)));
  }
}
