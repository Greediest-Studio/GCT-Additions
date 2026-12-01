package com.shiver.gct_additions;

import com.shiver.gct_additions.client.gui.GuiGUISanityAltar;
import com.shiver.gct_additions.common.inventory.SingleSlotContainer;
import com.shiver.gct_additions.common.blocks.BlockFinalliumContainer;
import com.shiver.gct_additions.common.blocks.BlockFinalliumContainerActive;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.math.BlockPos;
import com.shiver.gct_additions.client.gui.GuiEarthbound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public final class GctAdditionsGuiHandler implements IGuiHandler {
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GuiGUISanityAltar.GUIID) {
            return new GuiGUISanityAltar.SanityAltarContainer(world, x, y, z, player);
        }
        if (id == GuiEarthbound.GUIID) {
            return new GuiEarthbound.EarthboundContainer(world, x, y, z, player);
        }
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == SingleSlotContainer.GUI_ID && isFinallium(tile)) {
            return new SingleSlotContainer(player.inventory, (IInventory) tile);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return GctAdditions.proxy.getClientGuiElement(id, player, world, x, y, z);
    }
    private static boolean isFinallium(TileEntity tile) {
        return tile instanceof BlockFinalliumContainer.FinalliumContainerTileEntity
                || tile instanceof BlockFinalliumContainerActive.ActiveFinalliumContainerTileEntity;
    }
}
