package com.shiver.gct_additions.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityBeholder;
import com.shiver.gct_additions.common.entity.EntityWeatherEyevil.WeatherEyevilEntity;
import com.shiver.gct_additions.common.entity.EntityZjarugoth.ZjarugothEntity;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderBeholder<T extends EntityLiving> extends RenderLiving<T> {
    private final ResourceLocation skin;
    private final ResourceLocation glow;
    private final float modelScale;
    private final float modelBaseY;

    public RenderBeholder(RenderManager manager, String name, float modelScale, float shadowSize) {
        this(manager, name, modelScale, shadowSize, 0.0F);
    }

    public RenderBeholder(RenderManager manager, String name, float modelScale, float shadowSize, float modelBaseY) {
        super(manager, new BeholderModel(name), shadowSize);
        this.modelScale = modelScale;
        this.modelBaseY = modelBaseY;
        skin = new ResourceLocation(Tags.MOD_ID, "textures/entity/" + name + ".png");
        glow = new ResourceLocation(Tags.MOD_ID, "textures/entity/" + name + "_glow.png");
        addLayer(new GlowLayer());
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return skin;
    }

    @Override
    public boolean shouldRender(T entity, ICamera camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) return true;
        if (!(entity instanceof EntityBeholder)) return false;
        EntityBeholder beholder = (EntityBeholder) entity;
        return beholder.getMindBeamTicks() > 0 && camera.isBoundingBoxInFrustum(
                new AxisAlignedBB(beholder.getBeamOrigin(), beholder.getMindBeamEnd()).grow(0.12D));
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float yaw, float partial) {
        super.doRender(entity, x, y, z, yaw, partial);
        if (!renderOutlines && entity instanceof EntityBeholder && !entity.isInvisible()) {
            RenderBeholderMindBeam.render((EntityBeholder) entity, x, y, z, partial,
                    ((BeholderModel) getMainModel()).mindBeamOrigin((EntityBeholder) entity, partial));
        }
    }

    @Override
    protected void preRenderCallback(T entity, float partialTicks) {
        GlStateManager.scale(modelScale, modelScale, modelScale);
        GlStateManager.translate(0.0F, modelBaseY / 16.0F, 0.0F);
    }

    private final class GlowLayer implements LayerRenderer<T> {
        @Override
        public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks,
                float age, float yaw, float pitch, float scale) {
            if (entity.isInvisible() || renderOutlines) {
                return;
            }
            bindTexture(glow);
            // The atlas is transparent outside the luminous pixels. Alpha testing keeps the skin visible there.
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            try {
                BeholderModel model = (BeholderModel) getMainModel();
                model.render(entity, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
                if (model.chargingEyeMask != 0) {
                    renderCharge(model, age, scale);
                }
            } finally {
                setLightmap(entity);
            }
        }

        private void renderCharge(BeholderModel model, float age, float scale) {
            float intensity = 0.80F + 0.20F * MathHelper.sin(age * 0.65F);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            GlStateManager.depthMask(false);
            GlStateManager.color(0.72F, 0.95F, 1.0F, intensity);
            try {
                model.renderChargingEyes(scale);
            } finally {
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.depthMask(true);
                GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                GlStateManager.disableBlend();
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    private static final class BeholderModel extends ModelBase {
        private static final float RAD = (float) Math.PI / 180;
        private final Map<String, Bone> bones = new LinkedHashMap<>();
        private final Bone body;
        private final Animation hover;
        private final Animation blink;
        private final Animation roar;
        private final Animation summon;
        private final Animation mindBeam;
        private final ChargingEye[] chargeEyes;
        private int chargingEyeMask;

        BeholderModel(String name) {
            textureWidth = 256;
            textureHeight = 256;
            JsonObject data = loadModel(name);
            for (JsonElement entry : data.getAsJsonArray("bones")) {
                JsonObject definition = entry.getAsJsonObject();
                String boneName = definition.get("name").getAsString();
                Bone parent = definition.has("parent") ? bones.get(definition.get("parent").getAsString()) : null;
                bones.put(boneName, new Bone(this, boneName, definition, parent));
            }
            body = bones.get("body");
            JsonArray animations = data.getAsJsonArray("animations");
            Map<String, Animation> clips = new LinkedHashMap<>();
            for (JsonElement entry : animations) {
                JsonObject clip = entry.getAsJsonObject();
                clips.put(clip.get("name").getAsString(), new Animation(clip, bones));
            }
            hover = clips.get("hover");
            blink = clips.get("idle_blink");
            roar = clips.get("roar");
            summon = clips.get("summon");
            mindBeam = clips.get("mind_beam");
            chargeEyes = new ChargingEye["zjarugoth".equals(name) ? 8 : 0];
            for (int i = 0; i < chargeEyes.length; i++) {
                String stalk = "eyestalk_0" + (i + 1);
                String eye = stalk + "_eye";
                chargeEyes[i] = new ChargingEye(this, bones.get(stalk).part, bones.get(eye).part,
                        bones.get(eye + "_upper_lid").part, bones.get(eye + "_lower_lid").part);
            }
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw,
                float pitch, float scale, Entity entity) {
            for (Bone bone : bones.values()) {
                bone.resetPose();
            }
            float seconds = age / 20 + (entity.getEntityId() & 15) / 8.0F;
            hover.apply(seconds);
            ZjarugothEntity boss = entity instanceof ZjarugothEntity ? (ZjarugothEntity) entity : null;
            int roarTicks = boss == null ? 0 : boss.getRoarTicks();
            if (roar != null && roarTicks > 0) {
                float elapsed = ZjarugothEntity.ROAR_ANIMATION_TICKS - roarTicks + age - entity.ticksExisted;
                roar.apply(roar.duration * elapsed / ZjarugothEntity.ROAR_ANIMATION_TICKS);
            } else if (blink != null) {
                blink.apply(seconds);
            }
            if (summon != null && entity instanceof WeatherEyevilEntity) {
                int summonTicks = ((WeatherEyevilEntity) entity).getSummonTicks();
                if (summonTicks > 0) {
                    float elapsed = WeatherEyevilEntity.SUMMON_ANIMATION_TICKS - summonTicks + age - entity.ticksExisted;
                    summon.apply(summon.duration * elapsed / WeatherEyevilEntity.SUMMON_ANIMATION_TICKS);
                }
            }
            if (mindBeam != null && entity instanceof EntityBeholder) {
                int beamTicks = ((EntityBeholder) entity).getMindBeamTicks();
                if (beamTicks > 0) {
                    float elapsed = EntityBeholder.MIND_BEAM_ANIMATION_TICKS - beamTicks + age - entity.ticksExisted;
                    mindBeam.apply(mindBeam.duration * elapsed / EntityBeholder.MIND_BEAM_ANIMATION_TICKS);
                }
            }
            chargingEyeMask = boss == null ? 0 : boss.getSoulBeamEyes();
            for (int i = 0; i < chargeEyes.length; i++) {
                if ((chargingEyeMask & (1 << i)) != 0) {
                    chargeEyes[i].open();
                }
            }
            body.part.rotateAngleX += MathHelper.clamp(pitch, -35, 35) * RAD * 0.45F;
            body.part.rotateAngleY += MathHelper.clamp(yaw, -55, 55) * RAD * 0.65F;
        }

        @Override
        public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float yaw,
                float pitch, float scale) {
            body.part.render(scale);
        }

        /** Follow the animated socket, including the brief firing recoil. */
        net.minecraft.util.math.Vec3d mindBeamOrigin(EntityBeholder entity, float partial) {
            double x = 0, y = -4, z = -15;
            double c = Math.cos(body.part.rotateAngleX), s = Math.sin(body.part.rotateAngleX);
            double yy = y * c - z * s, zz = y * s + z * c; y = yy; z = zz;
            c = Math.cos(body.part.rotateAngleY); s = Math.sin(body.part.rotateAngleY);
            double xx = x * c + z * s; zz = -x * s + z * c; x = xx; z = zz;
            c = Math.cos(body.part.rotateAngleZ); s = Math.sin(body.part.rotateAngleZ);
            xx = x * c - y * s; yy = x * s + y * c; x = xx; y = yy;
            x += body.part.rotationPointX; y += body.part.rotationPointY; z += body.part.rotationPointZ;
            double yaw = Math.toRadians(entity.prevRenderYawOffset
                    + MathHelper.wrapDegrees(entity.renderYawOffset - entity.prevRenderYawOffset) * partial);
            double scale = EntityBeholder.MODEL_SCALE / 16.0D;
            return entity.getPositionVector().add((x * Math.cos(yaw) + z * Math.sin(yaw)) * scale,
                    (24.0D - y) * scale, (x * Math.sin(yaw) - z * Math.cos(yaw)) * scale);
        }

        void renderChargingEyes(float scale) {
            GlStateManager.pushMatrix();
            try {
                body.part.postRender(scale);
                for (int i = 0; i < chargeEyes.length; i++) {
                    if ((chargingEyeMask & (1 << i)) != 0) {
                        chargeEyes[i].render(scale);
                    }
                }
            } finally {
                GlStateManager.popMatrix();
            }
        }

        private static JsonObject loadModel(String name) {
            String path = "/assets/" + Tags.MOD_ID + "/models/entity/" + name + ".json";
            try (InputStream stream = BeholderModel.class.getResourceAsStream(path)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing beholder model " + path);
                }
                return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) {
                throw new IllegalStateException("Could not read beholder model " + path, e);
            }
        }

        private static float[] vector(JsonArray data) {
            return new float[] {data.get(0).getAsFloat(), data.get(1).getAsFloat(), data.get(2).getAsFloat()};
        }
    }

    private static final class ChargingEye {
        private final ModelRenderer stalk;
        private final ModelRenderer eye;
        private final BeholderPart upperLid;
        private final BeholderPart lowerLid;
        private final ModelRenderer iris;

        ChargingEye(ModelBase model, ModelRenderer stalk, ModelRenderer eye, BeholderPart upperLid,
                BeholderPart lowerLid) {
            this.stalk = stalk;
            this.eye = eye;
            this.upperLid = upperLid;
            this.lowerLid = lowerLid;
            iris = new ModelRenderer(model);
            // Reuse the eye's cuboids and glow-map UVs without its eyelid and flame children.
            iris.cubeList.addAll(eye.cubeList);
        }

        void open() {
            upperLid.heightScale = 0.0F;
            lowerLid.heightScale = 0.0F;
        }

        void render(float scale) {
            GlStateManager.pushMatrix();
            try {
                stalk.postRender(scale);
                eye.postRender(scale);
                iris.render(scale);
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    private static final class Bone {
        final BeholderPart part;
        final float[] pivot;
        final float[] translation;
        final float[] rotation;

        Bone(ModelBase model, String name, JsonObject definition, Bone parent) {
            part = new BeholderPart(model, name);
            pivot = BeholderModel.vector(definition.getAsJsonArray("pivot"));
            float[] parentPivot = parent == null ? new float[] {0, 24, 0} : parent.pivot;
            // The project uses absolute Y-up pivots. ModelRenderer uses Y-down offsets from the parent pivot.
            translation = new float[] {pivot[0] - parentPivot[0], parentPivot[1] - pivot[1], pivot[2] - parentPivot[2]};
            rotation = definition.has("rotation")
                    ? BeholderModel.vector(definition.getAsJsonArray("rotation")) : new float[3];
            if (parent != null) {
                parent.part.addChild(part);
            }
            if (definition.has("cubes")) {
                for (JsonElement box : definition.getAsJsonArray("cubes")) {
                    JsonObject cube = box.getAsJsonObject();
                    float[] origin = BeholderModel.vector(cube.getAsJsonArray("origin"));
                    JsonArray size = cube.getAsJsonArray("size");
                    JsonArray uv = cube.getAsJsonArray("uv");
                    int w = size.get(0).getAsInt();
                    int h = size.get(1).getAsInt();
                    int d = size.get(2).getAsInt();
                    part.setTextureOffset(uv.get(0).getAsInt(), uv.get(1).getAsInt());
                    part.addBox(origin[0] - pivot[0], pivot[1] - origin[1] - h, origin[2] - pivot[2], w, h, d);
                }
            }
        }

        void resetPose() {
            part.setRotationPoint(translation[0], translation[1], translation[2]);
            part.rotateAngleX = -rotation[0] * BeholderModel.RAD;
            part.rotateAngleY = rotation[1] * BeholderModel.RAD;
            part.rotateAngleZ = -rotation[2] * BeholderModel.RAD;
            part.heightScale = 1.0F;
        }
    }

    private static final class BeholderPart extends ModelRenderer {
        float heightScale = 1.0F;

        BeholderPart(ModelBase model, String name) {
            super(model, name);
        }

        @Override
        public void render(float scale) {
            if (heightScale <= 0.0F) {
                return;
            }
            if (heightScale == 1.0F) {
                super.render(scale);
                return;
            }
            // Eyelids extend vertically from an unrotated pivot at the edge of the eye.
            float pivotY = rotationPointY * scale;
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(0.0F, pivotY, 0.0F);
                GlStateManager.scale(1.0F, heightScale, 1.0F);
                GlStateManager.translate(0.0F, -pivotY, 0.0F);
                super.render(scale);
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    private static final class Animation {
        private final List<AnimationTrack> tracks = new ArrayList<>();
        private final float duration;
        private final boolean loop;

        Animation(JsonObject clip, Map<String, Bone> bones) {
            duration = clip.get("animation_length").getAsFloat();
            loop = clip.get("loop").getAsBoolean();
            for (Map.Entry<String, JsonElement> track : clip.getAsJsonObject("bones").entrySet()) {
                tracks.add(new AnimationTrack(bones.get(track.getKey()).part, track.getValue().getAsJsonArray()));
            }
        }

        void apply(float seconds) {
            float time = loop ? seconds % duration : MathHelper.clamp(seconds, 0.0F, duration);
            for (AnimationTrack track : tracks) {
                track.apply(time);
            }
        }
    }

    private static final class AnimationTrack {
        private final BeholderPart part;
        private final String channel;
        private final float[] times;
        private final float[][] values;

        AnimationTrack(BeholderPart part, JsonArray frames) {
            this.part = part;
            JsonObject first = frames.get(0).getAsJsonObject();
            channel = first.has("rotation") ? "rotation" : first.has("position") ? "position" : "scale";
            times = new float[frames.size()];
            values = new float[frames.size()][];
            for (int i = 0; i < frames.size(); i++) {
                JsonObject frame = frames.get(i).getAsJsonObject();
                times[i] = frame.get("time").getAsFloat();
                values[i] = BeholderModel.vector(frame.getAsJsonArray(channel));
            }
        }

        void apply(float time) {
            int next = 0;
            while (next < times.length - 1 && times[next] < time) {
                next++;
            }
            int previous = Math.max(next - 1, 0);
            float blend = next == previous ? 0 : MathHelper.clamp(
                    (time - times[previous]) / (times[next] - times[previous]), 0, 1);
            float x = interpolate(values[previous][0], values[next][0], blend);
            float y = interpolate(values[previous][1], values[next][1], blend);
            float z = interpolate(values[previous][2], values[next][2], blend);
            switch (channel) {
                case "rotation":
                    part.rotateAngleX -= x * BeholderModel.RAD;
                    part.rotateAngleY += y * BeholderModel.RAD;
                    part.rotateAngleZ -= z * BeholderModel.RAD;
                    break;
                case "position":
                    part.rotationPointX += x;
                    part.rotationPointY -= y;
                    part.rotationPointZ += z;
                    break;
                case "scale":
                    part.heightScale = y;
                    break;
                default:
                    throw new IllegalStateException("Unknown animation channel " + channel);
            }
        }

        private static float interpolate(float from, float to, float blend) {
            return from + (to - from) * blend;
        }
    }
}
