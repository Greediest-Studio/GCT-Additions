package com.shiver.gct_additions.proxy;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.gui.GuiEarthbound;
import com.shiver.gct_additions.client.gui.GuiGUISanityAltar;
import com.shiver.gct_additions.client.gui.GuiSingleSlot;
import com.shiver.gct_additions.client.gui.GuiSpellplagueOrigins;
import com.shiver.gct_additions.common.blocks.BlockFinalliumContainer;
import com.shiver.gct_additions.common.blocks.BlockFinalliumContainerActive;
import com.shiver.gct_additions.common.inventory.SingleSlotContainer;
import com.shiver.gct_additions.common.network.ClientTasks;
import com.shiver.gct_additions.misc.registry.GctAdditionsClientLifecycle;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {
    @Override
    public void openSpellplagueOrigins() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!(minecraft.currentScreen instanceof GuiSpellplagueOrigins)) {
            minecraft.displayGuiScreen(new GuiSpellplagueOrigins());
        }
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GuiGUISanityAltar.GUIID) {
            return new GuiGUISanityAltar.SanityAltarScreen(world, x, y, z, player);
        }
        if (id == GuiEarthbound.GUIID) {
            return new GuiEarthbound.EarthboundScreen(world, x, y, z, player);
        }
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == SingleSlotContainer.GUI_ID
                && (tile instanceof BlockFinalliumContainer.FinalliumContainerTileEntity
                    || tile instanceof BlockFinalliumContainerActive.ActiveFinalliumContainerTileEntity)) {
            return new GuiSingleSlot(player.inventory, (IInventory) tile);
        }
        return null;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ClientTasks.setScheduler(new MinecraftClientScheduler());
        super.preInit(event);
        OBJLoader.INSTANCE.addDomain(Tags.MOD_ID);
        GctAdditionsClientLifecycle.preInit(event, Tags.MOD_ID);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        GctAdditionsClientLifecycle.init(event);
    }
}
