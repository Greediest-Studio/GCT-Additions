package com.shiver.gct_additions.client.render;

import java.nio.FloatBuffer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

/** A TESR must leave the following block, item and portal passes untouched. */
final class FarRealmRenderState {
    private final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
    private final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
    private final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST), depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
    private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
    private final boolean rescale = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
    private final int depthFunction = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
    private final int alphaFunction = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
    private final float alphaReference = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
    private final int src = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dst = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
    private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
    private final float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
    private final FloatBuffer color = GLAllocation.createDirectFloatBuffer(16);
    private final boolean texture;
    private final int binding;

    FarRealmRenderState() {
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
    }

    void restore() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.bindTexture(binding);
        GlStateManager.depthMask(depthWrite);
        GlStateManager.depthFunc(depthFunction);
        GlStateManager.alphaFunc(alphaFunction, alphaReference);
        GlStateManager.tryBlendFuncSeparate(src, dst, srcAlpha, dstAlpha);
        if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
        if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
        if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
        if (alpha) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
        if (depth) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
        if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
        if (rescale) GlStateManager.enableRescaleNormal(); else GlStateManager.disableRescaleNormal();
        GlStateManager.color(color.get(0), color.get(1), color.get(2), color.get(3));
        GlStateManager.setActiveTexture(active);
    }
}
