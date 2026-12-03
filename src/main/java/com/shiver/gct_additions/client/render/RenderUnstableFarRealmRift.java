package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Independent layered ribbon renderer; the tear has a fixed orientation in space. */
@SideOnly(Side.CLIENT)
public final class RenderUnstableFarRealmRift extends Render<EntityUnstableFarRealmRift> {
    private static final ResourceLocation INTERIOR = new ResourceLocation(Tags.MOD_ID, "textures/effects/rift_inner.png");
    private static final ResourceLocation GLOW = new ResourceLocation(Tags.MOD_ID, "textures/effects/rift_glow.png");
    private static final int SEGMENTS = 28;

    public RenderUnstableFarRealmRift(RenderManager manager) {
        super(manager);
        shadowSize = 0.0F;
    }

    @Override
    public void doRender(EntityUnstableFarRealmRift rift, double x, double y, double z, float yaw, float partialTicks) {
        double time = rift.world.getTotalWorldTime() + partialTicks;
        double open = MathHelper.clamp((time - rift.getFormedTime()) / 45.0D, 0.0D, 1.0D);
        open = open * open * (3.0D - 2.0D * open);
        double height = rift.getRiftHeight() * (0.06D + 0.94D * open);
        double width = rift.getRiftWidth() * (0.025D + 0.975D * open);
        double offsetY = (rift.getRiftHeight() - height) * 0.5D;
        double phase = rift.getRiftIndex() * 2.618D + (rift.getEventId().getLeastSignificantBits() & 255) * 0.037D;
        double[][] shape = shape(time, phase, height, width);
        float oldLightX = OpenGlHelper.lastBrightnessX;
        float oldLightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + offsetY, z);
        GlStateManager.rotate(-rift.rotationYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        try {
            bindTexture(GLOW);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            strip(shape, 2.2D, 0.0D, 0.0D, 0.62F, 0.86F, 1.0F, 0.11F);
            strip(shape, 1.5D, 0.0D, 0.0D, 0.87F, 0.97F, 1.0F, 0.2F);

            GlStateManager.disableTexture2D();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            solidStrip(shape, 1.0D, 0.026D, 0.0D, 0.95F, 0.99F, 1.0F, 0.96F);
            GlStateManager.enableTexture2D();
            bindTexture(INTERIOR);
            strip(shape, 0.81D, 0.0D, -0.001D, 0.2F, 0.7F, 1.0F, 0.98F, time / 550.0D + phase, 1.0D);
            // A second, thinner sheet behind the first gives side views a visible edge.
            strip(shape, 0.81D, 0.0D, 0.045D, 0.15F, 0.48F, 0.9F, 0.9F, -time / 740.0D + phase, 1.4D);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            strip(shape, 0.73D, 0.0D, -0.003D, 0.46F, 0.91F, 1.0F, 0.28F,
                    -time / 270.0D + phase * 0.3D, 2.2D);
            sideFaces(shape);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldLightX, oldLightY);
            GlStateManager.depthMask(true);
            GlStateManager.enableAlpha();
            GlStateManager.enableTexture2D();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    /** Each sample holds center x, height, center z and half width. */
    static double[][] shape(double time, double phase, double height, double width) {
        double[][] shape = new double[SEGMENTS + 1][4];
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = i / (double) SEGMENTS;
            double taper = Math.pow(Math.max(0.0D, Math.sin(t * Math.PI)), 0.72D);
            double breath = 1.0D + Math.sin(time / 31.0D + phase + t * 3.0D) * 0.055D;
            shape[i][0] = Math.sin(t * 5.3D + phase) * 0.08D + Math.sin(time / 53.0D + t * 9.0D + phase) * 0.018D;
            shape[i][1] = t * height;
            shape[i][2] = Math.cos(t * 4.0D + phase + time / 110.0D) * 0.035D * taper;
            shape[i][3] = Math.max(0.002D, width * 0.5D * taper * breath);
        }
        return shape;
    }

    private static void strip(double[][] shape, double scale, double extra, double z,
            float red, float green, float blue, float alpha) {
        strip(shape, scale, extra, z, red, green, blue, alpha, 0.0D, 1.0D);
    }

    private static void strip(double[][] shape, double scale, double extra, double z,
            float red, float green, float blue, float alpha, double scroll, double repeats) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < shape.length - 1; i++) {
            double[] a = shape[i];
            double[] b = shape[i + 1];
            double aw = a[3] * scale + extra;
            double bw = b[3] * scale + extra;
            double av = i / (double) SEGMENTS * repeats + scroll;
            double bv = (i + 1) / (double) SEGMENTS * repeats + scroll;
            vertex(buffer, a[0] - aw, a[1], a[2] + z, 0.0D, av, red, green, blue, alpha);
            vertex(buffer, a[0] + aw, a[1], a[2] + z, 1.0D, av, red, green, blue, alpha);
            vertex(buffer, b[0] + bw, b[1], b[2] + z, 1.0D, bv, red, green, blue, alpha);
            vertex(buffer, b[0] - bw, b[1], b[2] + z, 0.0D, bv, red, green, blue, alpha);
        }
        Tessellator.getInstance().draw();
    }

    private static void solidStrip(double[][] shape, double scale, double extra, double z,
            float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < shape.length - 1; i++) {
            double[] a = shape[i];
            double[] b = shape[i + 1];
            double aw = a[3] * scale + extra;
            double bw = b[3] * scale + extra;
            buffer.pos(a[0] - aw, a[1], a[2] + z).color(red, green, blue, alpha).endVertex();
            buffer.pos(a[0] + aw, a[1], a[2] + z).color(red, green, blue, alpha).endVertex();
            buffer.pos(b[0] + bw, b[1], b[2] + z).color(red, green, blue, alpha).endVertex();
            buffer.pos(b[0] - bw, b[1], b[2] + z).color(red, green, blue, alpha).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    private static void sideFaces(double[][] shape) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < shape.length - 1; i++) {
                double[] a = shape[i];
                double[] b = shape[i + 1];
                double ax = a[0] + side * a[3] * 0.82D;
                double bx = b[0] + side * b[3] * 0.82D;
                vertex(buffer, ax, a[1], a[2] - 0.002D, 0.0D, i / 28.0D, 0.7F, 0.95F, 1.0F, 0.7F);
                vertex(buffer, ax, a[1], a[2] + 0.045D, 1.0D, i / 28.0D, 0.7F, 0.95F, 1.0F, 0.7F);
                vertex(buffer, bx, b[1], b[2] + 0.045D, 1.0D, (i + 1) / 28.0D, 0.7F, 0.95F, 1.0F, 0.7F);
                vertex(buffer, bx, b[1], b[2] - 0.002D, 0.0D, (i + 1) / 28.0D, 0.7F, 0.95F, 1.0F, 0.7F);
            }
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z, double u, double v,
            float red, float green, float blue, float alpha) {
        buffer.pos(x, y, z).tex(u, v).color(red, green, blue, alpha).endVertex();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityUnstableFarRealmRift entity) {
        return INTERIOR;
    }
}
