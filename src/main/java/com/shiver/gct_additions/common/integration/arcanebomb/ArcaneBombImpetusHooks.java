package com.shiver.gct_additions.common.integration.arcanebomb;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ArcaneBombImpetusHooks {
    private static final boolean ENABLED = Loader.isModLoaded("thaumicaugmentation");

    private ArcaneBombImpetusHooks() {}

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<TileEntity> event) {
        if (ENABLED && event.getObject() instanceof TileEntityArcaneBomb) {
            ArcaneBombImpetus.attach(event, (TileEntityArcaneBomb) event.getObject());
        }
    }

    public static void onLoad(TileEntityArcaneBomb tile) {
        if (ENABLED) ArcaneBombImpetus.onLoad(tile);
    }

    public static void tick(TileEntityArcaneBomb tile) {
        if (ENABLED && !tile.getWorld().isRemote && tile.getWorld().getTotalWorldTime() % 20 == 0) {
            ArcaneBombImpetus.tick(tile);
        }
    }

    public static void invalidate(TileEntityArcaneBomb tile) {
        if (ENABLED) ArcaneBombImpetus.unload(tile, true);
    }

    public static void onChunkUnload(TileEntityArcaneBomb tile) {
        if (ENABLED) ArcaneBombImpetus.unload(tile, false);
    }
}
