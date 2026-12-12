package com.shiver.gct_additions.client.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityPlaguechangedMaw;
import com.shiver.gct_additions.common.entity.EntityTheMadMow;
import com.shiver.gct_additions.common.entity.PlagueMawAttacks;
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

/** The editable Blockbench rig and its exported attack keyframes drive the in-game model. */
@SideOnly(Side.CLIENT)
public final class RenderPlaguechangedMaw extends RenderLiving<EntityPlaguechangedMaw> {
    private final ResourceLocation skin;
    private final ResourceLocation glow;

    public RenderPlaguechangedMaw(RenderManager manager) {
        this(manager, "plaguechanged_maw");
    }

    public RenderPlaguechangedMaw(RenderManager manager, String modelName) {
        super(manager, new MawModel(modelName), "the_mad_mow".equals(modelName) ? 2.0F : 1.5F);
        skin = new ResourceLocation(Tags.MOD_ID, "textures/entity/" + modelName + ".png");
        glow = new ResourceLocation(Tags.MOD_ID, "textures/entity/" + modelName + "_glow.png");
        addLayer(new GlowLayer());
    }

    @Override protected ResourceLocation getEntityTexture(EntityPlaguechangedMaw entity) { return skin; }

    @Override protected void preRenderCallback(EntityPlaguechangedMaw entity, float partial) {
        float scale = entity.getMawScale();
        GlStateManager.scale(scale, scale, scale);
    }

    @Override
    public boolean shouldRender(EntityPlaguechangedMaw entity, ICamera camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) return true;
        if (entity.getAction() != EntityPlaguechangedMaw.BREATH || !entity.isEntityAlive()) return false;
        Vec3d start = entity.getMouthOrigin();
        Vec3d end = PlagueMawAttacks.trace(entity.world, start, direction(entity), entity.getBreathRange());
        return camera.isBoundingBoxInFrustum(new AxisAlignedBB(start, end).grow(entity.getBreathRadius() + 0.3D));
    }

    @Override
    public void doRender(EntityPlaguechangedMaw entity, double x, double y, double z, float yaw, float partial) {
        super.doRender(entity, x, y, z, yaw, partial);
        if (entity.isInvisible() || !entity.isEntityAlive() || renderOutlines
                || entity.getAction() != EntityPlaguechangedMaw.BREATH) return;
        float elapsed = entity.getActionTicks() + partial;
        if (elapsed >= 80.0F) return;
        Vec3d mouth = entity.getMouthOrigin();
        Vec3d end = PlagueMawAttacks.trace(entity.world, mouth, direction(entity), entity.getBreathRange());
        Vec3d origin = mouth.subtract(entity.getPositionVector());
        Vec3d relativeEnd = origin.add(end.subtract(mouth));
        double clock = entity.ticksExisted + partial;
        double breathScale = entity.getBreathRadius() / PlagueMawAttacks.BREATH_RADIUS;
        RenderState before = new RenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, z);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            if (elapsed < 40.0F) {
                double charge = elapsed / 40.0D;
                glob(origin, (0.12D + 0.36D * charge) * breathScale, clock, 0.22F, 0.67F, 1.0F, 0.45F);
                Vec3d delta = relativeEnd.subtract(origin);
                double length = delta.length();
                Vec3d forward = delta.normalize();
                for (double d = 1.4D; d < length; d += 1.8D) {
                    Vec3d point = origin.add(forward.scale(d));
                    glob(point, 0.035D, clock, 0.12F, 0.45F, 0.9F, 0.23F);
                }
            } else {
                float fade = MathHelper.clamp((elapsed - 40.0F) / 3.0F, 0.0F, 1.0F)
                        * MathHelper.clamp((80.0F - elapsed) / 3.0F, 0.0F, 1.0F);
                stream(origin, relativeEnd, clock, breathScale, 0.06F, 0.22F, 0.68F, 0.65F * fade);
                stream(origin, relativeEnd, clock + 2.0D, 0.64D * breathScale, 0.13F, 0.66F, 0.98F, 0.70F * fade);
                Vec3d delta = relativeEnd.subtract(origin);
                double length = delta.length();
                Vec3d forward = delta.normalize();
                for (double d = (clock * 0.85D) % 2.8D; d < length; d += 2.8D) {
                    double ratio = d / Math.max(1.0D, length);
                    glob(origin.add(forward.scale(d)), 0.12D + ratio * 0.19D,
                            clock + d, 0.35F, 0.85F, 1.0F, 0.65F * fade);
                }
            }
        } finally {
            before.restore();
            GlStateManager.popMatrix();
        }
    }

    private static Vec3d direction(EntityPlaguechangedMaw entity) {
        double yaw = Math.toRadians(entity.getLockedYaw()), pitch = Math.toRadians(entity.getLockedPitch());
        return new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    /** Broad, moving lobes read as liquid spit rather than a thin straight laser. */
    static Vec3d[][] streamMesh(Vec3d start, Vec3d end, double time, double scale) {
        Vec3d delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.0001D) return new Vec3d[0][8];
        Vec3d forward = delta.scale(1.0D / length);
        Vec3d across = forward.crossProduct(Math.abs(forward.y) > 0.9D
                ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = across.crossProduct(forward).normalize();
        int steps = Math.max(1, (int) Math.ceil(length * 2.0D));
        Vec3d[][] rings = new Vec3d[steps + 1][8];
        for (int row = 0; row <= steps; row++) {
            double t = row / (double) steps;
            Vec3d center = start.add(delta.scale(t));
            double radius = (0.30D + Math.min(1.0D, length * t / 20.0D) * 0.70D)
                    * (0.86D + Math.sin(t * length * 2.6D - time * 0.9D) * 0.14D) * scale;
            for (int side = 0; side < 8; side++) {
                double angle = side * Math.PI / 4.0D;
                rings[row][side] = center.add(across.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
            }
        }
        return rings;
    }

    private static void stream(Vec3d start, Vec3d end, double clock, double scale, float r, float g, float b, float a) {
        Vec3d[][] mesh = streamMesh(start, end, clock, scale);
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
        Tessellator.getInstance().draw();
    }

    private static void glob(Vec3d center, double radius, double clock, float r, float g, float b, float a) {
        double width = radius * (0.90D + Math.sin(clock * 0.45D) * 0.1D);
        stream(center.add(0, -width, 0), center.add(0, width, 0), clock, width / 0.3D, r, g, b, a);
    }

    private static void vertex(BufferBuilder buffer, Vec3d p, float r, float g, float b, float a) {
        buffer.pos(p.x, p.y, p.z).color(r, g, b, a).endVertex();
    }

    private final class GlowLayer implements LayerRenderer<EntityPlaguechangedMaw> {
        @Override
        public void doRenderLayer(EntityPlaguechangedMaw entity, float limb, float amount,
                float partial, float age, float yaw, float pitch, float scale) {
            if (entity.isInvisible() || renderOutlines) return;
            bindTexture(glow);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            try { getMainModel().render(entity, limb, amount, age, yaw, pitch, scale); }
            finally { setLightmap(entity); }
        }
        @Override public boolean shouldCombineTextures() { return false; }
    }

    static final class MawModel extends ModelBase {
        final Map<String, RenderNothicMindwarp.Bone> bones = new LinkedHashMap<>();
        final Map<String, RenderNothicMindwarp.Animation> clips = new LinkedHashMap<>();
        final RenderNothicMindwarp.Bone body, head;
        MawModel() { this("plaguechanged_maw"); }
        MawModel(String modelName) { this(load(modelName)); }
        MawModel(JsonObject data) {
            textureWidth = data.has("texture_width") ? data.get("texture_width").getAsInt() : 256;
            textureHeight = data.has("texture_height") ? data.get("texture_height").getAsInt() : 256;
            for (JsonElement entry : data.getAsJsonArray("bones")) {
                JsonObject definition = entry.getAsJsonObject();
                String name = definition.get("name").getAsString();
                if (bones.containsKey(name)) throw new IllegalArgumentException("Duplicate Maw bone " + name);
                RenderNothicMindwarp.Bone parent = definition.has("parent") ? bones.get(definition.get("parent").getAsString()) : null;
                if (definition.has("parent") && parent == null) throw new IllegalArgumentException("Missing Maw parent for " + name);
                bones.put(name, new RenderNothicMindwarp.Bone(this, name, definition, parent));
            }
            body = bones.get("body"); head = bones.get("head");
            if (body == null || head == null) throw new IllegalArgumentException("Incomplete Maw rig");
            for (JsonElement entry : data.getAsJsonArray("animations")) {
                JsonObject definition = entry.getAsJsonObject();
                clips.put(definition.get("name").getAsString(), new RenderNothicMindwarp.Animation(definition, bones));
            }
            for (String name : new String[] {"idle", "walk", "melee", "slam", "volley", "breath"})
                if (!clips.containsKey(name)) throw new IllegalArgumentException("Missing Maw animation " + name);
        }
        @Override
        public void setRotationAngles(float limb, float amount, float age, float yaw, float pitch, float scale, Entity entity) {
            for (RenderNothicMindwarp.Bone bone : bones.values()) bone.resetPose();
            EntityPlaguechangedMaw maw = entity instanceof EntityPlaguechangedMaw ? (EntityPlaguechangedMaw) entity : null;
            int action = maw == null ? 0 : maw.getAction();
            if (action > 0 && action <= EntityTheMadMow.PLAGUE_ROAR) {
                String name = new String[] {"idle", "melee", "slam", "volley", "breath", "plague_roar"}[action];
                float partial = MathHelper.clamp(age - entity.ticksExisted, 0, 1);
                RenderNothicMindwarp.Animation clip = clips.get(name);
                if (clip != null) clip.apply((maw.getActionTicks() + partial) / 20.0F, 1.0F);
                if (action == EntityPlaguechangedMaw.BREATH) head.part.rotateAngleX += maw.getLockedPitch() * (float) Math.PI / 180.0F;
            } else {
                float movement = MathHelper.clamp(amount * 3.0F, 0, 1);
                clips.get("idle").apply(age / 20.0F + (entity.getEntityId() & 15) * 0.11F, 1 - movement);
                RenderNothicMindwarp.Animation walk = clips.get("walk");
                walk.apply(limb * 0.6662F / ((float) Math.PI * 2) * walk.duration, movement);
                head.part.rotateAngleY += MathHelper.clamp(yaw, -25, 25) * (float) Math.PI / 180.0F;
                head.part.rotateAngleX += MathHelper.clamp(pitch, -15, 15) * (float) Math.PI / 180.0F;
            }
        }
        @Override public void render(Entity entity, float limb, float amount, float age, float yaw, float pitch, float scale) { body.part.render(scale); }
        private static JsonObject load(String modelName) {
            String path = "/assets/" + Tags.MOD_ID + "/models/entity/" + modelName + ".json";
            try (InputStream stream = MawModel.class.getResourceAsStream(path)) {
                if (stream == null) throw new IllegalStateException("Missing Maw model " + path);
                return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) { throw new IllegalStateException("Cannot load Maw model", e); }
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
        // LWJGL 2 validates glGetFloat buffers against its largest 16-float result.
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
