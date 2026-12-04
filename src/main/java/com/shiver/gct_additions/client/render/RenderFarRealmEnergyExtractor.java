package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.tile.TileEntityFarRealmEnergyExtractor;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Discrete red energy packets travel from the rift into the machine's crystal point. */
@SideOnly(Side.CLIENT)
public final class RenderFarRealmEnergyExtractor extends TileEntitySpecialRenderer<TileEntityFarRealmEnergyExtractor> {
    private static final double TRAVEL_TICKS = 30.0D;

    @Override
    public void render(TileEntityFarRealmEnergyExtractor tile, double x, double y, double z,
            float partial, int destroyStage, float alpha) {
        if (tile.getWorld() == null || tile.isInvalid() || destroyStage >= 0) return;
        Vec3d source = tile.getSourceCenter();
        Vec3d target = tile.getCrystalTip();
        long last = tile.getLastExtractionTime();
        double age = tile.getWorld().getTotalWorldTime() + partial - last;
        if (source == null || last < 0 || age < -1 || age > 25 || source.squareDistanceTo(target) > 64) return;
        float fade = (float) Math.max(0, 1.0D - Math.max(0, age - 10.0D) / 15.0D);
        Vec3d origin = new Vec3d(tile.getPos());
        Vec3d start = source.subtract(origin), end = target.subtract(origin);
        FarRealmRenderState before = new FarRealmRenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, z);
            GlStateManager.disableLighting();
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            double time = tile.getWorld().getTotalWorldTime() + partial;
            for (int i = 0; i < 3; i++) {
                double progress = time / TRAVEL_TICKS + i / 3.0D;
                progress -= Math.floor(progress);
                pulse(start, end, progress, 0.105D, 0.72F, 0.035F, 0.14F, fade * 0.15F);
                pulse(start, end, progress, 0.038D, 1, 0.12F, 0.2F, fade * 0.9F);
                pulse(start, end, progress, 0.012D, 1, 0.72F, 0.69F, fade);
            }
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }

    /** Closed octahedral packets stay on the source-to-crystal segment, including arrival. */
    static Vec3d[] pulseMesh(Vec3d source, Vec3d target, double progress, double radius) {
        Vec3d delta = target.subtract(source);
        double length = delta.length();
        if (!Double.isFinite(length) || length < 0.0001D || radius <= 0 || !Double.isFinite(progress)) return new Vec3d[0];
        Vec3d direction = delta.scale(1.0D / length);
        Vec3d across = direction.crossProduct(Math.abs(direction.y) > 0.9D ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = across.crossProduct(direction).normalize();
        double position = Math.max(0, Math.min(1, progress)) * length;
        double rear = Math.max(0, position - 0.30D), front = Math.min(length, position + 0.06D);
        double middle = (rear + front) * 0.5D;
        Vec3d a = source.add(direction.scale(rear)), b = source.add(direction.scale(front));
        Vec3d center = source.add(direction.scale(middle));
        Vec3d[] rim = new Vec3d[8], mesh = new Vec3d[48];
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI * 0.25D;
            rim[i] = center.add(across.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
        }
        for (int i = 0; i < 8; i++) {
            int at = i * 6, next = (i + 1) & 7;
            mesh[at] = a; mesh[at + 1] = rim[i]; mesh[at + 2] = rim[next];
            mesh[at + 3] = b; mesh[at + 4] = rim[next]; mesh[at + 5] = rim[i];
        }
        return mesh;
    }

    private static void pulse(Vec3d source, Vec3d target, double progress, double radius,
            float red, float green, float blue, float alpha) {
        Vec3d[] mesh = pulseMesh(source, target, progress, radius);
        if (mesh.length == 0) return;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (Vec3d vertex : mesh) buffer.pos(vertex.x, vertex.y, vertex.z).color(red, green, blue, alpha).endVertex();
        Tessellator.getInstance().draw();
    }
}
