package com.shiver.gct_additions.client.gui;

import com.shiver.gct_additions.common.inventory.SingleSlotContainer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiSingleSlot extends GuiContainer {
    private final IInventory inventory;

    public GuiSingleSlot(InventoryPlayer player, IInventory inventory) {
        super(new SingleSlotContainer(player, inventory));
        this.inventory = inventory;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(inventory.getDisplayName().getUnformattedText(), 8, 6, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xFFC6C6C6);
        for (Slot slot : inventorySlots.inventorySlots) {
            int x = guiLeft + slot.xPos;
            int y = guiTop + slot.yPos;
            drawRect(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
            drawRect(x, y, x + 16, y + 16, 0xFF8B8B8B);
        }
        GlStateManager.color(1, 1, 1, 1);
    }
}
