package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.entity.EntityBeholder;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** A short violet psychic ray, using the server's obstruction-clipped endpoint. */
@SideOnly(Side.CLIENT)
final class RenderBeholderMindBeam {
    private RenderBeholderMindBeam() {}

    static void render(EntityBeholder entity, double x, double y, double z, float partial) {
        render(entity, x, y, z, partial, entity.getBeamOrigin());
    }

    static void render(EntityBeholder entity, double x, double y, double z, float partial, Vec3d origin) {
        if (entity.isDead || entity.getMindBeamTicks() <= 0) return;
        Vec3d source = origin.subtract(entity.getPositionVector());
        Vec3d end = entity.getMindBeamEnd().subtract(entity.getPositionVector());
        if (source.squareDistanceTo(end) < 0.0001D) return;
        float alpha = MathHelper.clamp((entity.getMindBeamTicks() - partial)
                / EntityBeholder.MIND_BEAM_ANIMATION_TICKS, 0, 1);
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
            tube(source, end, 0.09D, 0.72F, 0.18F, 1, alpha * 0.16F);
            tube(source, end, 0.032D, 0.95F, 0.54F, 1, alpha * 0.75F);
            tube(source, end, 0.011D, 1, 0.88F, 1, alpha);
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }

    static Vec3d[][] beamMesh(Vec3d source, Vec3d end, double radius) {
        Vec3d delta = end.subtract(source);
        double length = delta.length();
        if (!Double.isFinite(length) || length < 0.0001D) return new Vec3d[0][8];
        Vec3d direction = delta.scale(1 / length);
        Vec3d across = direction.crossProduct(Math.abs(direction.y) > 0.9D
                ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = across.crossProduct(direction).normalize();
        Vec3d[][] mesh = new Vec3d[2][8];
        for (int ring = 0; ring < 2; ring++) for (int side = 0; side < 8; side++) {
            double angle = side * Math.PI / 4;
            mesh[ring][side] = (ring == 0 ? source : end).add(across.scale(radius * Math.cos(angle)))
                    .add(up.scale(radius * Math.sin(angle)));
        }
        return mesh;
    }

    private static void tube(Vec3d source, Vec3d end, double radius, float red, float green, float blue, float alpha) {
        Vec3d[][] mesh = beamMesh(source, end, radius);
        if (mesh.length == 0) return;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 8; i++) {
            int next = (i + 1) & 7;
            vertex(buffer, mesh[0][i], red, green, blue, alpha);
            vertex(buffer, mesh[0][next], red, green, blue, alpha);
            vertex(buffer, mesh[1][next], red, green, blue, alpha);
            vertex(buffer, mesh[1][i], red, green, blue, alpha);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder buffer, Vec3d point, float red, float green, float blue, float alpha) {
        buffer.pos(point.x, point.y, point.z).color(red, green, blue, alpha).endVertex();
    }
}
