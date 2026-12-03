package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.client.BluefireRendering;
import com.shiver.gct_additions.common.entity.EntityPlagueMawFireball;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Animated atlas flames wrap a bright icy core; no vanilla orange fire is used. */
@SideOnly(Side.CLIENT)
public final class RenderPlagueMawFireball extends Render<EntityPlagueMawFireball> {
    public RenderPlagueMawFireball(RenderManager manager) { super(manager); }

    @Override
    public void doRender(EntityPlagueMawFireball ball, double x, double y, double z, float yaw, float partial) {
        float previousX = OpenGlHelper.lastBrightnessX, previousY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        try {
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.translate(x, y + ball.height * 0.5D, z);
            GlStateManager.rotate(180.0F - renderManager.playerViewY, 0, 1, 0);
            float pitch = renderManager.options.thirdPersonView == 2 ? renderManager.playerViewX : -renderManager.playerViewX;
            GlStateManager.rotate(pitch, 1, 0, 0);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.depthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            if (renderOutlines) { GlStateManager.enableColorMaterial(); GlStateManager.enableOutlineMode(getTeamColor(ball)); }
            TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
            float pulse = 0.94F + (float) Math.sin((ball.ticksExisted + partial) * 0.8F) * 0.06F;
            quad(atlas.getAtlasSprite(BluefireRendering.FIRE_1.toString()), 0.58D * pulse, 0.64D * pulse, 0.0D, 1, 1, 1, 0.9F);
            GlStateManager.rotate(90.0F + (ball.ticksExisted + partial) * 3.0F, 0, 0, 1);
            quad(atlas.getAtlasSprite(BluefireRendering.FIRE_0.toString()), 0.45D * pulse, 0.58D * pulse, -0.01D, 0.8F, 0.94F, 1.0F, 0.88F);
            quad(atlas.getAtlasSprite(BluefireRendering.FIRE_1.toString()), 0.25D, 0.32D, -0.02D, 0.9F, 1.0F, 1.0F, 1.0F);
        } finally {
            if (renderOutlines) { GlStateManager.disableOutlineMode(); GlStateManager.disableColorMaterial(); }
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousX, previousY);
            GlStateManager.depthMask(true);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.popMatrix();
        }
        super.doRender(ball, x, y, z, yaw, partial);
    }

    private static void quad(TextureAtlasSprite sprite, double w, double h, double z,
            float r, float g, float b, float a) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.pos(-w, -h, z).tex(sprite.getMinU(), sprite.getMaxV()).color(r, g, b, a).endVertex();
        buffer.pos(w, -h, z).tex(sprite.getMaxU(), sprite.getMaxV()).color(r, g, b, a).endVertex();
        buffer.pos(w, h, z).tex(sprite.getMaxU(), sprite.getMinV()).color(r, g, b, a).endVertex();
        buffer.pos(-w, h, z).tex(sprite.getMinU(), sprite.getMinV()).color(r, g, b, a).endVertex();
        Tessellator.getInstance().draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityPlagueMawFireball ball) { return TextureMap.LOCATION_BLOCKS_TEXTURE; }
}
