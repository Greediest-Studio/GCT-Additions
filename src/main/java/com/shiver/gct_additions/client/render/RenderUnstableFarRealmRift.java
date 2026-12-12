package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import java.nio.FloatBuffer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

/** A round aperture with a thin rim that ripples about each point's local tangent. */
@SideOnly(Side.CLIENT)
public final class RenderUnstableFarRealmRift extends Render<EntityUnstableFarRealmRift> {
    private static final ResourceLocation INTERIOR = new ResourceLocation(Tags.MOD_ID, "textures/effects/rift_inner.png");
    private static final int SEGMENTS = 128;
    static final double RIM_WIDTH = 0.05D;
    static final double HALO_WIDTH = 0.18D;
    private static final double HALF_DEPTH = 0.018D;
    private static final double MAX_RIM_ANGLE = 0.58D;

    public RenderUnstableFarRealmRift(RenderManager manager) {
        super(manager);
        shadowSize = 0;
    }

    @Override
    public boolean shouldRender(EntityUnstableFarRealmRift rift, ICamera camera, double x, double y, double z) {
        return rift.isInRangeToRender3d(x, y, z) && camera.isBoundingBoxInFrustum(renderBounds(rift));
    }

    static AxisAlignedBB renderBounds(EntityUnstableFarRealmRift rift) {
        double horizontal = Math.max(rift.getRenderWidth(0), rift.getRenderWidth(1)) * 0.5D + RIM_WIDTH + HALO_WIDTH;
        double vertical = Math.max(rift.getRenderHeight(0), rift.getRenderHeight(1)) * 0.5D + RIM_WIDTH + HALO_WIDTH;
        double yaw = Math.toRadians(rift.rotationYaw);
        double depth = HALF_DEPTH + (RIM_WIDTH + HALO_WIDTH) * Math.sin(MAX_RIM_ANGLE);
        double dx = Math.abs(Math.cos(yaw)) * horizontal + Math.abs(Math.sin(yaw)) * depth;
        double dz = Math.abs(Math.sin(yaw)) * horizontal + Math.abs(Math.cos(yaw)) * depth;
        double cy = rift.posY + rift.getRiftHeight() * 0.5D;
        return new AxisAlignedBB(rift.posX - dx, cy - vertical, rift.posZ - dz,
                rift.posX + dx, cy + vertical, rift.posZ + dz).grow(0.01D);
    }

    @Override
    public void doRender(EntityUnstableFarRealmRift rift, double x, double y, double z, float yaw, float partialTicks) {
        double time = rift.world.getTotalWorldTime() + partialTicks;
        double open = openingScale(rift, partialTicks);
        double height = rift.getRenderHeight(partialTicks) * open;
        double width = rift.getRenderWidth(partialTicks) * open;
        if (height < 0.002D || width < 0.002D) return;
        double phase = phase(rift);
        double[][] aperture = animatedOutline(rift, partialTicks, 0);
        double[][] rim = animatedOutline(rift, partialTicks, RIM_WIDTH);
        RenderState before = new RenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y + rift.getRiftHeight() * 0.5D, z);
            GlStateManager.rotate(-rift.rotationYaw, 0, 1, 0);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);

            // Only the aperture grows. Rim/halo distances are always world units.
            GlStateManager.disableTexture2D();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            double[][] middleGlow = animatedOutline(rift, partialTicks, RIM_WIDTH + HALO_WIDTH * 0.35D);
            double[][] outerGlow = animatedOutline(rift, partialTicks, RIM_WIDTH + HALO_WIDTH);
            ring(rim, middleGlow, 0, 0.45F, 0.84F, 1, 0.19F, 0.055F);
            ring(middleGlow, outerGlow, 0, 0.45F, 0.84F, 1, 0.055F, 0);

            GlStateManager.enableTexture2D();
            bindTexture(INTERIOR);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            disc(aperture, time * 0.0018D + phase, time / 550.0D, 1, 0.35F, 0.78F, 1, 0.98F);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            disc(aperture, -time * 0.0013D + phase, -time / 740.0D, 1.6D, 0.45F, 0.9F, 1, 0.14F);

            GlStateManager.disableTexture2D();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            float flash = rift.getSummonFlash(partialTicks);
            if (flash > 0) disc(aperture, 0, 0, 1, 0.76F, 0.95F, 1, flash * 0.82F);
            ring(aperture, rim, -HALF_DEPTH, 0.95F, 0.99F, 1, 1, 1);
            ring(aperture, rim, HALF_DEPTH, 0.95F, 0.99F, 1, 1, 1);
            wall(rim, 0.83F, 0.95F, 1);
            wall(aperture, 0.76F, 0.92F, 1);
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }

    static double openingScale(EntityUnstableFarRealmRift rift, float partial) {
        double open = MathHelper.clamp((rift.world.getTotalWorldTime() + partial - rift.getFormedTime()) / 45.0D, 0, 1);
        return 0.025D + 0.975D * open * open * (3 - 2 * open);
    }

    private static double phase(EntityUnstableFarRealmRift rift) {
        return rift.getRiftIndex() * 2.618D + (rift.getEventId().getLeastSignificantBits() & 255) * 0.037D;
    }

    /** The aperture edge is a hinge; rotate its normal about the tangent, never scale its width. */
    static double[][] animatedOutline(EntityUnstableFarRealmRift rift, float partial, double offset) {
        double opening = openingScale(rift, partial);
        double height = rift.getRenderHeight(partial) * opening;
        double width = rift.getRenderWidth(partial) * opening;
        double rx = Math.max(0.000001D, width * 0.5D), ry = Math.max(0.000001D, height * 0.5D);
        double envelope = MathHelper.clamp(Math.min(height, width) / 1.3D, 0, 1);
        double time = rift.world.getTotalWorldTime() + partial;
        double phase = phase(rift);
        double[][] points = new double[SEGMENTS + 1][3];
        for (int i = 0; i < SEGMENTS; i++) {
            double theta = i * Math.PI * 2 / SEGMENTS;
            double cos = Math.cos(theta), sin = Math.sin(theta);
            double nx = cos / rx, ny = sin / ry;
            double length = Math.hypot(nx, ny);
            double angle = envelope * (0.42D * Math.sin(theta * 3 - time * 0.075D + phase)
                    + 0.16D * Math.sin(theta * 5 + time * 0.047D - phase));
            double radial = offset * Math.cos(angle);
            points[i][0] = cos * rx + radial * nx / length;
            points[i][1] = sin * ry + radial * ny / length;
            points[i][2] = offset * Math.sin(angle);
        }
        points[SEGMENTS] = points[0].clone();
        return points;
    }

    /** An exact ellipse, offset along its unit normal to keep the rim equally thin everywhere. */
    static double[][] outline(double height, double width, double offset) {
        double rx = Math.max(0.000001D, width * 0.5D), ry = Math.max(0.000001D, height * 0.5D);
        double[][] points = new double[SEGMENTS + 1][2];
        for (int i = 0; i < SEGMENTS; i++) {
            double angle = i * Math.PI * 2 / SEGMENTS;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double nx = cos / rx, ny = sin / ry;
            double length = Math.sqrt(nx * nx + ny * ny);
            points[i][0] = cos * rx + offset * nx / length;
            points[i][1] = sin * ry + offset * ny / length;
        }
        points[SEGMENTS] = points[0].clone();
        return points;
    }

    /** Clip the flowing texture to a filled disc instead of stretching a strip between two tips. */
    private static void disc(double[][] edge, double rotation, double scroll, double repeat,
            float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < SEGMENTS; i++) {
            buffer.pos(0, 0, 0).tex(0.5D, 0.5D + scroll).color(red, green, blue, alpha).endVertex();
            for (int j = i; j <= i + 1; j++) {
                double angle = j * Math.PI * 2 / SEGMENTS + rotation;
                buffer.pos(edge[j][0], edge[j][1], edge[j][2])
                        .tex(0.5D + Math.cos(angle) * 0.5D * repeat, 0.5D + Math.sin(angle) * 0.5D * repeat + scroll)
                        .color(red, green, blue, alpha).endVertex();
            }
        }
        Tessellator.getInstance().draw();
    }

    private static void ring(double[][] inside, double[][] outside, double z,
            float red, float green, float blue, float innerAlpha, float outerAlpha) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < SEGMENTS; i++) {
            colorVertex(buffer, inside[i], z, red, green, blue, innerAlpha);
            colorVertex(buffer, outside[i], z, red, green, blue, outerAlpha);
            colorVertex(buffer, outside[i + 1], z, red, green, blue, outerAlpha);
            colorVertex(buffer, inside[i + 1], z, red, green, blue, innerAlpha);
        }
        Tessellator.getInstance().draw();
    }

    private static void wall(double[][] edge, float red, float green, float blue) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < SEGMENTS; i++) {
            colorVertex(buffer, edge[i], -HALF_DEPTH, red, green, blue, 1);
            colorVertex(buffer, edge[i], HALF_DEPTH, red, green, blue, 1);
            colorVertex(buffer, edge[i + 1], HALF_DEPTH, red, green, blue, 1);
            colorVertex(buffer, edge[i + 1], -HALF_DEPTH, red, green, blue, 1);
        }
        Tessellator.getInstance().draw();
    }

    private static void colorVertex(BufferBuilder buffer, double[] point, double z,
            float red, float green, float blue, float alpha) {
        buffer.pos(point[0], point[1], point[2] + z).color(red, green, blue, alpha).endVertex();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityUnstableFarRealmRift entity) { return INTERIOR; }

    private static final class RenderState {
        final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST), depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int src = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dst = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        final FloatBuffer color = GLAllocation.createDirectFloatBuffer(16);
        final boolean texture;
        final int textureBinding;
        RenderState() {
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
            textureBinding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        }
        void restore() {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.bindTexture(textureBinding);
            GlStateManager.depthMask(depthWrite);
            GlStateManager.tryBlendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (alpha) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            if (depth) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            GlStateManager.color(color.get(0), color.get(1), color.get(2), color.get(3));
            GlStateManager.setActiveTexture(active);
        }
    }
}
