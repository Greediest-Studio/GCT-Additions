package com.shiver.gct_additions.misc.registry;

import com.shiver.gct_additions.common.entity.GctAdditionsEntities;
import com.shiver.gct_additions.client.gui.overlay.OverlayBlueScreenOverlay;
import com.shiver.gct_additions.client.gui.overlay.OverlaySanityRender;
import com.shiver.gct_additions.client.gui.overlay.OverlayTconState;
import com.shiver.gct_additions.client.render.StarlandRenderers;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public final class GctAdditionsClientLifecycle {
    private GctAdditionsClientLifecycle() {
    }

    public static void preInit(FMLPreInitializationEvent event, String modId) {
        OBJLoader.INSTANCE.addDomain(modId);
        GctAdditionsEntities.registerRenderers(event);
        StarlandRenderers.register();
        com.shiver.gct_additions.client.ReplacementEntityRenderers.register();
    }

    public static void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new OverlaySanityRender.SanityOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new OverlayBlueScreenOverlay.BlueScreenOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new OverlayTconState());
    }
}
