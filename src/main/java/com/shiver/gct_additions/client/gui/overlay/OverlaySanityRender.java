package com.shiver.gct_additions.client.gui.overlay;

import com.shiver.gct_additions.common.events.SanityEvents;
import com.shiver.gct_additions.common.events.SanityRenderDisplayOverlayIngame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class OverlaySanityRender {
  private OverlaySanityRender() {
  }

  public static class SanityOverlayRenderer {
    private boolean visible;

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public void onClientTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event) {
      if (event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        visible = player != null && SanityRenderDisplayOverlayIngame.run(player);
      }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    @SideOnly(Side.CLIENT)
    public void eventHandler(RenderGameOverlayEvent.Post event) {
      if (event.getType() == RenderGameOverlayEvent.ElementType.HELMET) {
        int posX = event.getResolution().getScaledWidth() / 2;
        int posY = event.getResolution().getScaledHeight() / 2;
        EntityPlayerSP entityPlayerSP = (Minecraft.getMinecraft()).player;
        if (entityPlayerSP == null) return;
        if (visible) {
          (Minecraft.getMinecraft()).fontRenderer.drawString("San", posX + -9, posY + -94, -1);
          (Minecraft.getMinecraft()).fontRenderer.drawString("" + SanityEvents.getSanity(entityPlayerSP) + "", posX + -7, posY + -85, -1);
        }
      }
    }
  }
}

