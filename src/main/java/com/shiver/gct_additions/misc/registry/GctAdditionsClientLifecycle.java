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
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                com.shiver.gct_additions.common.tile.TileEntityFarRealmEnergyExtractor.class,
                new com.shiver.gct_additions.client.render.RenderFarRealmEnergyExtractor());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter.class,
                new com.shiver.gct_additions.client.render.RenderFarRealmConverter());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                com.shiver.gct_additions.common.tile.TileEntityFarRealmPortalDiffuser.class,
                new com.shiver.gct_additions.client.render.RenderFarRealmPortalDiffuser());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                com.shiver.gct_additions.common.tile.TileEntityFarRealmRelay.class,
                new com.shiver.gct_additions.client.render.RenderFarRealmRelay());
        com.shiver.gct_additions.client.ArcaneDetonationEffects.register();
        com.shiver.gct_additions.client.render.FarRealmEnergyNetworkEffects.register();
        com.shiver.gct_additions.client.ArcanePlagueAtmosphere.register();
        com.shiver.gct_additions.client.BluefireRendering.register();
        com.shiver.gct_additions.client.PlaguegazerBeamEffects.register();
        com.shiver.gct_additions.client.ReplacementEntityRenderers.register();
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.shiver.gct_additions.common.entity.EntityNothicMindwarp.class,
                com.shiver.gct_additions.client.render.RenderNothicMindwarp::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.shiver.gct_additions.common.entity.EntityPlaguechangedRaider.class,
                com.shiver.gct_additions.client.render.RenderPlaguechangedRaider::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.shiver.gct_additions.common.entity.EntityNothicPlaguegazer.class,
                com.shiver.gct_additions.client.render.RenderNothicPlaguegazer::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.shiver.gct_additions.common.entity.EntityPlaguechangedMaw.class,
                com.shiver.gct_additions.client.render.RenderPlaguechangedMaw::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.shiver.gct_additions.common.entity.EntityPlagueMawFireball.class,
                com.shiver.gct_additions.client.render.RenderPlagueMawFireball::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.shiver.gct_additions.common.entity.EntityPlagueCrystal.class,
                com.shiver.gct_additions.client.render.RenderPlagueCrystal::new);
    }

    public static void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new OverlaySanityRender.SanityOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new OverlayBlueScreenOverlay.BlueScreenOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new OverlayTconState());
    }
}
