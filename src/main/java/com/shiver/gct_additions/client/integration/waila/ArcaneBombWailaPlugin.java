package com.shiver.gct_additions.client.integration.waila;

import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import java.util.List;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ArcaneBombWailaPlugin implements IWailaDataProvider {
    private static final String TAG = "GctArcaneBombReadout";

    public static void register(IWailaRegistrar registrar) {
        ArcaneBombWailaPlugin plugin = new ArcaneBombWailaPlugin();
        registrar.registerBodyProvider(plugin, BlockArcaneBomb.class);
        registrar.registerNBTProvider(plugin, BlockArcaneBomb.class);
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound data,
                                      World world, BlockPos pos) {
        if (tile instanceof TileEntityArcaneBomb) {
            data.setTag(TAG, ArcaneBombReadout.snapshot((TileEntityArcaneBomb) tile));
        }
        return data;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor,
                                     IWailaConfigHandler config) {
        NBTTagCompound data = accessor.getNBTData();
        if (data != null && data.hasKey(TAG, 10)) {
            ArcaneBombReadout.addLines(data.getCompoundTag(TAG), line -> tooltip.add(line.getFormattedText()));
        }
        return tooltip;
    }
}
