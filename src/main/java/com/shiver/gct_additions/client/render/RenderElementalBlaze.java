package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityBligtz;
import com.shiver.gct_additions.common.entity.EntityBnatuz;
import com.shiver.gct_additions.common.entity.EntityBninz;
import com.shiver.gct_additions.common.entity.EntityBthdz;
import com.shiver.gct_additions.misc.registry.GctAdditionsItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBlaze;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderElementalBlaze<T extends EntityLiving> extends RenderLiving<T> {
    private final ResourceLocation texture;

    private RenderElementalBlaze(RenderManager manager, ResourceLocation texture) {
        super(manager, new ModelBlaze(), 0.5F);
        this.texture = texture;
    }

    public static void register() {
        registerElement(EntityBligtz.BligtzEntity.class, "bligtz",
                EntityBligtz.BligtzProjectileEntity.class, GctAdditionsItems.STORM_BLIGTZ_DUST);
        registerElement(EntityBnatuz.BnatuzEntity.class, "bnatuz",
                EntityBnatuz.BnatuzProjectileEntity.class, GctAdditionsItems.STORM_BNATUZ_DUST);
        registerElement(EntityBninz.BninzEntity.class, "bninz",
                EntityBninz.BninzProjectileEntity.class, GctAdditionsItems.STORM_BNINZ_DUST);
        registerElement(EntityBthdz.BthdzEntity.class, "bthdz",
                EntityBthdz.BthdzProjectileEntity.class, GctAdditionsItems.STORM_BTHDZ_DUST);
    }

    private static <M extends EntityLiving, P extends Entity> void registerElement(
            Class<M> mob, String skin, Class<P> projectile, Item dust) {
        ResourceLocation texture = new ResourceLocation(Tags.MOD_ID, "textures/" + skin + ".png");
        RenderingRegistry.registerEntityRenderingHandler(mob, manager -> new RenderElementalBlaze<>(manager, texture));
        RenderingRegistry.registerEntityRenderingHandler(projectile,
                manager -> new RenderSnowball<>(manager, dust, Minecraft.getMinecraft().getRenderItem()));
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return texture;
    }
}
