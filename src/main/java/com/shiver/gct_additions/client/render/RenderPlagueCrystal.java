package com.shiver.gct_additions.client.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityPlagueCrystal;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

/** Pixel-painted, slowly turning support crystal with a permanent sky-blue conduit. */
@SideOnly(Side.CLIENT)
public final class RenderPlagueCrystal extends RenderLiving<EntityPlagueCrystal> {
    private static final ResourceLocation SKIN = new ResourceLocation(Tags.MOD_ID, "textures/entity/plague_crystal.png");
    private static final ResourceLocation GLOW = new ResourceLocation(Tags.MOD_ID, "textures/entity/plague_crystal_glow.png");

    public RenderPlagueCrystal(RenderManager manager) {
        super(manager, new CrystalModel(), 0.0F);
        addLayer(new GlowLayer());
    }

    @Override protected ResourceLocation getEntityTexture(EntityPlagueCrystal entity) { return SKIN; }

    @Override
    protected void preRenderCallback(EntityPlagueCrystal entity, float partial) {
        float scale = entity.getManifestation(partial);
        GlStateManager.scale(scale, scale, scale);
    }

    @Override
    public boolean shouldRender(EntityPlagueCrystal entity, ICamera camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) return true;
        EntityUnstableFarRealmRift parent = entity.getLoadedParentRift();
        if (parent == null) return false;
        BeamContact contact = beamContact(beamOrigin(entity), parent, 0);
        return contact != null && camera.isBoundingBoxInFrustum(new AxisAlignedBB(beamOrigin(entity), contact.point).grow(0.5D));
    }

    @Override
    public void doRender(EntityPlagueCrystal entity, double x, double y, double z, float yaw, float partial) {
        if (entity.getManifestation(partial) > 0.001F) super.doRender(entity, x, y, z, yaw, partial);
        if (entity.isDead || entity.isInvisible() || renderOutlines
                || entity.getParentId().getMostSignificantBits() == 0 && entity.getParentId().getLeastSignificantBits() == 0) return;
        renderFormationGlow(entity, x, y, z, partial);
        float conduit = entity.getConduitStrength(partial);
        if (conduit <= 0.001F) return;
        // The animated root pivots at the mineral's center; follow its tiny
        // hover motion so the beam visibly remains attached to the core.
        CrystalModel model = (CrystalModel) getMainModel();
        Vec3d start = new Vec3d(0, (24.0D - model.body.part.rotationPointY) / 16.0D, 0);
        EntityUnstableFarRealmRift parent = entity.getLoadedParentRift();
        if (parent == null) return;
        BeamContact contact = beamContact(entity.getPositionVector().add(start), parent, partial);
        if (contact == null) return;
        Vec3d end = contact.point.subtract(entity.getPositionVector());
        end = start.add(end.subtract(start).scale(conduit));
        if (start.squareDistanceTo(end) < 0.0001D) return;
        float pulse = MathHelper.clamp((entity.getPulseTicks() - partial) / EntityPlagueCrystal.PULSE_TICKS, 0, 1);
        double width = (0.065D + pulse * 0.12D) * conduit;
        double clock = entity.ticksExisted + partial;
        RenderState before = new RenderState();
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
            beam(start, end, width * 2.4D, clock, contact.normal, 0.18F, 0.62F, 1, 0.12F + pulse * 0.11F);
            beam(start, end, width, clock, contact.normal, 0.25F, 0.78F, 1, 0.52F + pulse * 0.18F);
            beam(start, end, width * 0.30D, clock, contact.normal, 0.82F, 0.97F, 1, 0.88F);
        } finally {
            before.restore();
            GlStateManager.popMatrix();
        }
    }

    private static Vec3d beamOrigin(EntityPlagueCrystal entity) {
        return entity.getPositionVector().add(0, entity.height * 0.52D, 0);
    }

    private void renderFormationGlow(EntityPlagueCrystal entity, double x, double y, double z, float partial) {
        float age = entity.getFormationAge() + partial;
        if (age >= EntityUnstableFarRealmRift.STARTUP_TICKS) return;
        float intensity = MathHelper.clamp(age / 12, 0, 1)
                * (1 - MathHelper.clamp((age - 45) / 35, 0, 1));
        if (intensity <= 0) return;
        RenderState before = new RenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y + 1.1D, z);
            GlStateManager.rotate(-renderManager.playerViewY, 0, 1, 0);
            GlStateManager.rotate(renderManager.playerViewX, 1, 0, 0);
            GlStateManager.disableLighting();
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            double radius = (0.12D + 0.18D * entity.getManifestation(partial)) * (0.94D + 0.06D * Math.sin(age * 0.22D));
            BufferBuilder buffer = Tessellator.getInstance().getBuffer();
            buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 32; i++) {
                buffer.pos(0, 0, 0).color(0.7F, 0.96F, 1, 0.55F * intensity).endVertex();
                for (int j = i; j <= i + 1; j++) {
                    double a = j * Math.PI / 16;
                    buffer.pos(Math.cos(a) * radius * 2, Math.sin(a) * radius * 2, 0)
                            .color(0.15F, 0.7F, 1, 0).endVertex();
                }
            }
            Tessellator.getInstance().draw();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 7; i++) {
                double a = age * 0.065D + i * Math.PI * 2 / 7;
                double orbit = radius * (1.2D + 0.5D * Math.sin(i * 2.4D + age * 0.07D));
                double px = Math.cos(a) * orbit, py = Math.sin(a) * orbit;
                double size = 0.014D + 0.008D * Math.sin(age * 0.2D + i);
                buffer.pos(px - size, py - size, 0).color(0.7F, 0.95F, 1, intensity).endVertex();
                buffer.pos(px + size, py - size, 0).color(0.7F, 0.95F, 1, intensity).endVertex();
                buffer.pos(px + size, py + size, 0).color(0.7F, 0.95F, 1, intensity).endVertex();
                buffer.pos(px - size, py + size, 0).color(0.7F, 0.95F, 1, intensity).endVertex();
            }
            Tessellator.getInstance().draw();
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }

    static final class BeamContact {
        final Vec3d point, normal;
        BeamContact(Vec3d point, Vec3d normal) { this.point = point; this.normal = normal; }
    }

    /** Meet the rim's fixed inner hinge; the white edge can flutter without pulling the beam off-center. */
    static BeamContact beamContact(Vec3d source, EntityUnstableFarRealmRift rift, float partial) {
        double opening = RenderUnstableFarRealmRift.openingScale(rift, partial);
        double height = rift.getRenderHeight(partial) * opening;
        double width = rift.getRenderWidth(partial) * opening;
        if (rift.isDead || height < 0.002D || width < 0.002D) return null;
        Vec3d center = rift.getPositionVector().add(0, rift.getRiftHeight() * 0.5D, 0);
        Vec3d local = source.subtract(center);
        double yaw = Math.toRadians(rift.rotationYaw), cos = Math.cos(yaw), sin = Math.sin(yaw);
        double u = local.x * cos + local.z * sin, v = local.y;
        double[][] rim = RenderUnstableFarRealmRift.outline(height, width, 0);
        double entry = -1;
        Vec3d normal = null;
        for (int i = 0; i < rim.length - 1; i++) {
            double ex = rim[i + 1][0] - rim[i][0], ey = rim[i + 1][1] - rim[i][1];
            double length = Math.hypot(ex, ey);
            if (length < 1.0E-12D) continue;
            double nu = ey / length, nv = -ex / length;
            double distance = nu * (u - rim[i][0]) + nv * (v - rim[i][1]);
            if (distance <= 0) continue;
            double towards = nu * u + nv * v;
            if (towards <= 1.0E-12D) continue;
            double t = distance / towards;
            if (t > entry) {
                entry = t;
                normal = new Vec3d(nu * cos, nv, nu * sin);
            }
        }
        // An origin already inside the aperture must not draw across its interior.
        if (normal == null || entry < 0 || entry > 1) return null;
        return new BeamContact(source.add(center.subtract(source).scale(entry)), normal);
    }

    /** Eight-sided sections stay on the exact line joining crystal and portal. */
    static Vec3d[][] beamMesh(Vec3d start, Vec3d end, double radius, double clock) {
        Vec3d delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.0001D) return new Vec3d[0][8];
        Vec3d direction = delta.scale(1.0D / length);
        Vec3d across = direction.crossProduct(Math.abs(direction.y) > 0.9D ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = across.crossProduct(direction).normalize();
        int segments = Math.max(1, Math.min(64, (int) Math.ceil(length * 2)));
        Vec3d[][] mesh = new Vec3d[segments + 1][8];
        for (int row = 0; row <= segments; row++) {
            double t = row / (double) segments;
            Vec3d center = start.add(delta.scale(t));
            double width = radius * (0.92D + Math.sin(clock * 0.35D - t * length * 3) * 0.08D);
            for (int side = 0; side < 8; side++) {
                double angle = side * Math.PI * 0.25D;
                mesh[row][side] = center.add(across.scale(Math.cos(angle) * width)).add(up.scale(Math.sin(angle) * width));
            }
        }
        return mesh;
    }

    /** Clip every layer to the rim's outward supporting plane, including the wider hit pulse. */
    static Vec3d[][] beamMesh(Vec3d start, Vec3d end, double radius, double clock, Vec3d clipNormal) {
        Vec3d[][] mesh = beamMesh(start, end, radius, clock);
        if (mesh.length < 2) return mesh;
        Vec3d outward = start.subtract(end).normalize();
        double alignment = clipNormal.dotProduct(outward);
        if (alignment <= 1.0E-8D) return new Vec3d[0][8];
        for (int row = 0; row < mesh.length; row++) for (int side = 0; side < 8; side++) {
            double distance = clipNormal.dotProduct(mesh[row][side].subtract(end));
            if (distance < 0 || row == mesh.length - 1) {
                mesh[row][side] = mesh[row][side].subtract(outward.scale(distance / alignment));
            }
        }
        return mesh;
    }

    private static void beam(Vec3d start, Vec3d end, double radius, double clock, Vec3d clipNormal, float r, float g, float b, float a) {
        Vec3d[][] mesh = beamMesh(start, end, radius, clock, clipNormal);
        if (mesh.length < 2) return;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int row = 0; row < mesh.length - 1; row++) for (int side = 0; side < 8; side++) {
            int next = (side + 1) & 7;
            vertex(buffer, mesh[row][side], r, g, b, a);
            vertex(buffer, mesh[row][next], r, g, b, a);
            vertex(buffer, mesh[row + 1][next], r, g, b, a);
            vertex(buffer, mesh[row + 1][side], r, g, b, a);
        }
        // A luminous cap joins the beam to the white rim without crossing the aperture.
        Vec3d[] tip = mesh[mesh.length - 1];
        for (int side = 0; side < 8; side++) {
            vertex(buffer, end, r, g, b, a);
            vertex(buffer, tip[side], r, g, b, a);
            vertex(buffer, tip[(side + 1) & 7], r, g, b, a);
            vertex(buffer, end, r, g, b, a);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder buffer, Vec3d p, float r, float g, float b, float a) {
        buffer.pos(p.x, p.y, p.z).color(r, g, b, a).endVertex();
    }

    private final class GlowLayer implements LayerRenderer<EntityPlagueCrystal> {
        @Override
        public void doRenderLayer(EntityPlagueCrystal entity, float limb, float amount,
                float partial, float age, float yaw, float pitch, float scale) {
            if (entity.isInvisible() || renderOutlines) return;
            bindTexture(GLOW);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            try { getMainModel().render(entity, limb, amount, age, yaw, pitch, scale); }
            finally { setLightmap(entity); }
        }
        @Override public boolean shouldCombineTextures() { return false; }
    }

    static final class CrystalModel extends ModelBase {
        final Map<String, RenderNothicMindwarp.Bone> bones = new LinkedHashMap<>();
        final Map<String, RenderNothicMindwarp.Animation> clips = new LinkedHashMap<>();
        final RenderNothicMindwarp.Bone body;
        CrystalModel() { this(load()); }
        CrystalModel(JsonObject data) {
            textureWidth = data.has("texture_width") ? data.get("texture_width").getAsInt() : 128;
            textureHeight = data.has("texture_height") ? data.get("texture_height").getAsInt() : 128;
            for (JsonElement entry : data.getAsJsonArray("bones")) {
                JsonObject definition = entry.getAsJsonObject();
                String name = definition.get("name").getAsString();
                RenderNothicMindwarp.Bone parent = definition.has("parent") ? bones.get(definition.get("parent").getAsString()) : null;
                if (bones.containsKey(name) || definition.has("parent") && parent == null) throw new IllegalArgumentException("Invalid crystal bone " + name);
                bones.put(name, new RenderNothicMindwarp.Bone(this, name, definition, parent));
            }
            body = bones.get("body");
            if (body == null) throw new IllegalArgumentException("Missing crystal root");
            for (JsonElement entry : data.getAsJsonArray("animations")) {
                JsonObject clip = entry.getAsJsonObject();
                clips.put(clip.get("name").getAsString(), new RenderNothicMindwarp.Animation(clip, bones));
            }
            if (!clips.containsKey("idle")) throw new IllegalArgumentException("Missing crystal idle animation");
        }
        @Override
        public void setRotationAngles(float limb, float amount, float age, float yaw, float pitch, float scale, Entity entity) {
            for (RenderNothicMindwarp.Bone bone : bones.values()) bone.resetPose();
            clips.get("idle").apply(age / 20.0F + (entity.getEntityId() & 7) * 0.31F, 1);
            if (entity instanceof EntityPlagueCrystal) {
                EntityPlagueCrystal crystal = (EntityPlagueCrystal) entity;
                RenderNothicMindwarp.Animation hurt = clips.get("hurt");
                if (hurt != null && crystal.getPulseTicks() > 0) {
                    float partial = MathHelper.clamp(age - entity.ticksExisted, 0, 1);
                    hurt.apply((EntityPlagueCrystal.PULSE_TICKS - crystal.getPulseTicks() + partial) / 20.0F, 1);
                }
            }
        }
        @Override public void render(Entity entity, float limb, float amount, float age, float yaw, float pitch, float scale) { body.part.render(scale); }
        private static JsonObject load() {
            String path = "/assets/" + Tags.MOD_ID + "/models/entity/plague_crystal.json";
            try (InputStream stream = CrystalModel.class.getResourceAsStream(path)) {
                if (stream == null) throw new IllegalStateException("Missing crystal model " + path);
                return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) { throw new IllegalStateException("Cannot load crystal model", e); }
        }
    }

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
        RenderState() {
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        }
        void restore() {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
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
