package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** The inserted item remains physically visible above the conversion altar. */
@SideOnly(Side.CLIENT)
public final class RenderFarRealmConverter extends TileEntitySpecialRenderer<TileEntityFarRealmConverter> {
    @Override
    public void render(TileEntityFarRealmConverter tile, double x, double y, double z,
            float partial, int destroyStage, float alpha) {
        if (tile.getWorld() == null || tile.isInvalid()) return;
        ItemStack item = tile.getDisplayedItem();
        if (item.isEmpty()) return;
        double time = tile.getWorld().getTotalWorldTime() + partial;
        double phase = (tile.getPos().toLong() & 31) * 0.17D;
        double itemHeight = 1.18D + Math.sin(time * 0.08D + phase) * 0.045D;
        FarRealmRenderState before = new FarRealmRenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x + 0.5D, y, z + 0.5D);
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(0, itemHeight, 0);
                renderItem(item, time);
            } finally {
                GlStateManager.popMatrix();
            }
            boolean working = tile.isWorking();
            float flash = tile.getCompletionFlash(partial);
            if (working || flash > 0) {
                drawConversion(working, tile.getVisualProgress(partial), itemHeight, flash, alpha);
            }
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }

    private static void renderItem(ItemStack item, double time) {
        GlStateManager.rotate((float) (time * 1.3D % 360), 0, 1, 0);
        GlStateManager.scale(0.85D, 0.85D, 0.85D);
        GlStateManager.enableTexture2D();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1, 1, 1, 1);
        Minecraft.getMinecraft().getRenderItem().renderItem(item, ItemCameraTransforms.TransformType.GROUND);
    }

    private static void drawConversion(boolean working, double progress, double itemHeight, float flash, float alpha) {
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableDepth();
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.color(1, 1, 1, 1);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        if (working) {
            double rise = smoothStep(progress / 60);
            double gather = smoothStep((progress - 60) / 38);
            float intensity = (float) ((0.18D + 0.82D * smoothStep(progress / 14)) * alpha);
            for (int corner = 0; corner < 4; corner++) {
                double x = (corner & 1) == 0 ? -0.375D : 0.375D;
                double z = (corner & 2) == 0 ? -0.375D : 0.375D;
                double lastX = x, lastY = 0.875D, lastZ = z;
                sparkle(buffer, x, lastY + 0.006D, z, 0.059D, 0.022D, intensity * 0.55F);
                for (int segment = 1; segment <= 8; segment++) {
                    double t = segment / 8D;
                    double radius = 1 - gather * t * t;
                    double nextX = x * radius, nextZ = z * radius;
                    double nextY = beamHeight(itemHeight, rise, gather, t);
                    float strength = intensity * (float) (0.85D - 0.40D * t + 0.35D * gather * t);
                    ribbon(buffer, lastX, lastY, lastZ, nextX, nextY, nextZ, x, z, 0.054D, strength * 0.14F);
                    ribbon(buffer, lastX, lastY, lastZ, nextX, nextY, nextZ, x, z, 0.013D, strength * 0.8F);
                    lastX = nextX;
                    lastY = nextY;
                    lastZ = nextZ;
                }
                for (int mote = 0; mote < 3; mote++) {
                    double t = (progress / 21D + corner * 0.17D + mote / 3D) % 1D;
                    double radius = 1 - gather * t * t;
                    double size = 0.013D + 0.008D * Math.sin(Math.PI * t);
                    sparkle(buffer, x * radius, beamHeight(itemHeight, rise, gather, t), z * radius,
                            size, size * 1.3D, intensity * (float) Math.sin(Math.PI * t));
                }
            }
        }
        if (flash > 0) {
            double spread = 0.18D + (1 - flash) * 0.20D;
            sparkle(buffer, 0, itemHeight, 0, spread, spread * 0.20D, flash * alpha);
            sparkle(buffer, 0, itemHeight, 0, spread * 0.18D, spread * 0.85D, flash * alpha);
        }
        tessellator.draw();
    }

    private static double smoothStep(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    private static double beamHeight(double itemHeight, double rise, double gather, double t) {
        double height = 0.03D + 0.24D * rise;
        return 0.875D + t * (height + gather * (itemHeight - 0.875D - height))
                + 0.08D * gather * Math.sin(t * Math.PI);
    }

    private static void ribbon(BufferBuilder b, double x0, double y0, double z0, double x1, double y1,
            double z1, double cornerX, double cornerZ, double width, float opacity) {
        double dx = cornerZ * width, dz = -cornerX * width;
        vertex(b, x0 - dx, y0, z0 - dz, opacity);
        vertex(b, x0 + dx, y0, z0 + dz, opacity);
        vertex(b, x1 + dx, y1, z1 + dz, opacity);
        vertex(b, x1 - dx, y1, z1 - dz, opacity);
        // A second ribbon follows the bend and stays visible along the first ribbon's edge.
        double radial = Math.hypot(x1 - x0, z1 - z0);
        double length = Math.hypot(radial, y1 - y0);
        double slope = (y1 - y0) / length;
        double up = radial / length * width * 0.53D;
        dx = cornerX * width * slope;
        dz = cornerZ * width * slope;
        vertex(b, x0 - dx, y0 - up, z0 - dz, opacity);
        vertex(b, x0 + dx, y0 + up, z0 + dz, opacity);
        vertex(b, x1 + dx, y1 + up, z1 + dz, opacity);
        vertex(b, x1 - dx, y1 - up, z1 - dz, opacity);
    }

    private static void sparkle(BufferBuilder b, double x, double y, double z, double w, double h, float opacity) {
        vertex(b, x - w, y, z, 0);
        vertex(b, x, y + h, z, opacity);
        vertex(b, x + w, y, z, 0);
        vertex(b, x, y - h, z, opacity);
        vertex(b, x, y, z - w, 0);
        vertex(b, x, y + h, z, opacity);
        vertex(b, x, y, z + w, 0);
        vertex(b, x, y - h, z, opacity);
    }

    private static void vertex(BufferBuilder b, double x, double y, double z, float opacity) {
        b.pos(x, y, z).color(0.94F, 0.98F, 1F, opacity).endVertex();
    }
}
