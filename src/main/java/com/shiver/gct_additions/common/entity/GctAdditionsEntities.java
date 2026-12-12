package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.client.render.RenderElementalBlaze;
import com.shiver.gct_additions.client.render.RenderZethurStormBall;
import com.shiver.gct_additions.common.entity.EntityAncientShoggoth;
import com.shiver.gct_additions.common.entity.EntityApocalypseCube;
import com.shiver.gct_additions.common.entity.EntityApocalypseHolder;
import com.shiver.gct_additions.common.entity.EntityApocalypseKnight;
import com.shiver.gct_additions.common.entity.EntityBloodyShoggoth;
import com.shiver.gct_additions.common.entity.EntityBlueFlameBeholder;
import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth;
import com.shiver.gct_additions.common.entity.EntityElf;
import com.shiver.gct_additions.common.entity.EntityMixtureShoggoth;
import com.shiver.gct_additions.common.entity.EntityRemnantWandering;
import com.shiver.gct_additions.common.entity.EntityReversedElf;
import com.shiver.gct_additions.common.entity.EntityRottened;
import com.shiver.gct_additions.common.entity.EntityShadowBase;
import com.shiver.gct_additions.common.entity.EntityWeatherEyevil;
import com.shiver.gct_additions.common.entity.EntityWeatherWaterRod;
import com.shiver.gct_additions.common.entity.EntityZethur;
import com.shiver.gct_additions.common.entity.EntityZjarugoth;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class GctAdditionsEntities {
    private GctAdditionsEntities() {
    }

    public static void init(FMLInitializationEvent event) {
        EntityDarkerLesserShoggoth.init(event);
        EntityReversedElf.init(event);
        EntityRottened.init(event);
        EntityShadowBase.init(event);
    }

    @SideOnly(Side.CLIENT)
    public static void registerRenderers(FMLPreInitializationEvent event) {
        EntityAncientShoggoth.registerRenderers(event);
        EntityApocalypseCube.registerRenderers(event);
        EntityApocalypseHolder.registerRenderers(event);
        EntityApocalypseKnight.registerRenderers(event);
        RenderElementalBlaze.register();
        EntityBloodyShoggoth.registerRenderers(event);
        EntityBlueFlameBeholder.registerRenderers(event);
        RenderingRegistry.registerEntityRenderingHandler(EntityBeholder.class,
                manager -> new com.shiver.gct_additions.client.render.RenderBeholder<>(manager, "beholder", 0.44F, 0.30F));
        EntityDarkerLesserShoggoth.registerRenderers(event);
        EntityElf.registerRenderers(event);
        EntityMixtureShoggoth.registerRenderers(event);
        EntityRemnantWandering.registerRenderers(event);
        EntityReversedElf.registerRenderers(event);
        EntityRottened.registerRenderers(event);
        EntityShadowBase.registerRenderers(event);
        EntityWeatherEyevil.registerRenderers(event);
        EntityWeatherWaterRod.registerRenderers(event);
        EntityZethur.registerRenderers(event);
        RenderingRegistry.registerEntityRenderingHandler(EntityZethurStormBall.class, RenderZethurStormBall::new);
        EntityZjarugoth.registerRenderers(event);
        RenderingRegistry.registerEntityRenderingHandler(EntityTheMadMow.class,
                manager -> new com.shiver.gct_additions.client.render.RenderPlaguechangedMaw(manager, "the_mad_mow"));
    }
}
