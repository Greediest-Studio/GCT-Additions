package com.shiver.gct_additions.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityNothicPlaguegazer;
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
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the Blockbench rig and the same keyframes exported in its editable project. */
@SideOnly(Side.CLIENT)
public final class RenderNothicPlaguegazer extends RenderLiving<EntityNothicPlaguegazer> {
    private static final ResourceLocation SKIN = new ResourceLocation(Tags.MOD_ID,
            "textures/entity/nothic_plaguegazer.png");
    private static final ResourceLocation GLOW = new ResourceLocation(Tags.MOD_ID,
            "textures/entity/nothic_plaguegazer_glow.png");

    public RenderNothicPlaguegazer(RenderManager manager) {
        super(manager, new PlaguegazerModel(), 0.65F);
        addLayer(new GlowLayer());
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityNothicPlaguegazer entity) {
        return SKIN;
    }

    @Override
    protected void applyRotations(EntityNothicPlaguegazer entity, float age, float yaw, float partialTicks) {
        // The body and eye continue to face the original firing direction while
        // charging. Following a moving target here would conceal the dodge window.
        super.applyRotations(entity, age, entity.getAttackTicks() > 0 ? entity.getLockedYaw() : yaw, partialTicks);
    }

    private final class GlowLayer implements LayerRenderer<EntityNothicPlaguegazer> {
        @Override
        public void doRenderLayer(EntityNothicPlaguegazer entity, float limbSwing, float limbSwingAmount,
                float partialTicks, float age, float yaw, float pitch, float scale) {
            if (entity.isInvisible() || renderOutlines) return;
            bindTexture(GLOW);
            // Non-luminous texels are transparent, so only the eye and bluefire veins
            // receive full brightness. The ordinary skin still uses the world's light.
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            try {
                getMainModel().render(entity, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
            } finally {
                setLightmap(entity);
            }
        }

        @Override
        public boolean shouldCombineTextures() { return false; }
    }

    static final class PlaguegazerModel extends ModelBase {
        private static final float RAD = (float) Math.PI / 180.0F;
        final Map<String, Bone> bones = new LinkedHashMap<>();
        final Map<String, Animation> clips = new LinkedHashMap<>();
        private final Bone body;
        private final Bone head;
        private final Bone eyeAim;

        PlaguegazerModel() { this(loadModel()); }

        PlaguegazerModel(JsonObject data) {
            textureWidth = data.has("texture_width") ? data.get("texture_width").getAsInt() : 256;
            textureHeight = data.has("texture_height") ? data.get("texture_height").getAsInt() : 256;
            for (JsonElement entry : data.getAsJsonArray("bones")) {
                JsonObject definition = entry.getAsJsonObject();
                String name = definition.get("name").getAsString();
                if (bones.containsKey(name)) throw new IllegalArgumentException("Duplicate Nothic bone " + name);
                Bone parent = null;
                if (definition.has("parent")) {
                    String parentName = definition.get("parent").getAsString();
                    parent = bones.get(parentName);
                    if (parent == null) throw new IllegalArgumentException("Missing Nothic parent " + parentName);
                }
                bones.put(name, new Bone(this, name, definition, parent));
            }
            body = bones.get("body");
            head = bones.get("head");
            if (body == null || head == null) throw new IllegalArgumentException("Incomplete Nothic rig");
            // The optional aiming joint is placed at the pupil itself, so pitch
            // does not move the eye away from the server's fixed beam origin.
            eyeAim = bones.containsKey("eye_aim") ? bones.get("eye_aim") : head;
            for (JsonElement entry : data.getAsJsonArray("animations")) {
                JsonObject definition = entry.getAsJsonObject();
                clips.put(definition.get("name").getAsString(), new Animation(definition, bones));
            }
            if (!clips.containsKey("idle") || !clips.containsKey("walk") || !clips.containsKey("attack")) {
                throw new IllegalArgumentException("Missing Nothic idle, walk or attack animation");
            }
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw,
                float pitch, float scale, Entity entity) {
            for (Bone bone : bones.values()) bone.resetPose();
            EntityNothicPlaguegazer gazer = entity instanceof EntityNothicPlaguegazer
                    ? (EntityNothicPlaguegazer) entity : null;
            int remaining = gazer == null ? 0 : gazer.getAttackTicks();
            if (remaining > 0) {
                Animation blink = clips.get("idle_blink");
                if (blink != null) blink.apply(0.0F, 1.0F);
                float partialTicks = MathHelper.clamp(age - entity.ticksExisted, 0.0F, 1.0F);
                float elapsed = EntityNothicPlaguegazer.ATTACK_ANIMATION_TICKS - remaining + partialTicks;
                clips.get("attack").apply(elapsed / 20.0F, 1.0F);
                eyeAim.part.rotateAngleX += gazer.getLockedPitch() * RAD;
            } else {
                float seconds = age / 20.0F + (entity.getEntityId() & 15) * 0.17F;
                float movement = MathHelper.clamp(limbSwingAmount * 3.0F, 0.0F, 1.0F);
                clips.get("idle").apply(seconds, 1.0F - movement);
                Animation walking = clips.get("walk");
                // The phase follows distance travelled, rather than wall-clock time.
                walking.apply(limbSwing * 0.6662F / ((float) Math.PI * 2.0F) * walking.duration, movement);
                Animation blink = clips.get("idle_blink");
                if (blink != null) blink.apply(seconds, 1.0F);
                head.part.rotateAngleY += MathHelper.clamp(yaw, -38.0F, 38.0F) * RAD * 0.65F;
                head.part.rotateAngleX += MathHelper.clamp(pitch, -25.0F, 25.0F) * RAD * 0.5F;
            }
        }

        @Override
        public void render(Entity entity, float limbSwing, float limbSwingAmount, float age,
                float yaw, float pitch, float scale) {
            body.part.render(scale);
        }

        private static JsonObject loadModel() {
            String path = "/assets/" + Tags.MOD_ID + "/models/entity/nothic_plaguegazer.json";
            try (InputStream stream = PlaguegazerModel.class.getResourceAsStream(path)) {
                if (stream == null) throw new IllegalStateException("Missing Nothic model " + path);
                return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) {
                throw new IllegalStateException("Could not load Nothic model", e);
            }
        }

        private static float[] vector(JsonArray data) {
            return new float[] {data.get(0).getAsFloat(), data.get(1).getAsFloat(), data.get(2).getAsFloat()};
        }
    }

    static final class Bone {
        final PlaguegazerPart part;
        final float[] pivot;
        final float[] translation;
        final float[] rotation;

        Bone(ModelBase model, String name, JsonObject definition, Bone parent) {
            part = new PlaguegazerPart(model, name);
            pivot = PlaguegazerModel.vector(definition.getAsJsonArray("pivot"));
            float[] parentPivot = parent == null ? new float[] {0, 24, 0} : parent.pivot;
            translation = new float[] {pivot[0] - parentPivot[0], parentPivot[1] - pivot[1], pivot[2] - parentPivot[2]};
            rotation = definition.has("rotation") ? PlaguegazerModel.vector(definition.getAsJsonArray("rotation")) : new float[3];
            if (parent != null) parent.part.addChild(part);
            if (definition.has("cubes")) {
                for (JsonElement entry : definition.getAsJsonArray("cubes")) {
                    JsonObject cube = entry.getAsJsonObject();
                    float[] origin = PlaguegazerModel.vector(cube.getAsJsonArray("origin"));
                    JsonArray size = cube.getAsJsonArray("size");
                    JsonArray uv = cube.getAsJsonArray("uv");
                    int w = size.get(0).getAsInt(), h = size.get(1).getAsInt(), d = size.get(2).getAsInt();
                    part.setTextureOffset(uv.get(0).getAsInt(), uv.get(1).getAsInt());
                    part.addBox(origin[0] - pivot[0], pivot[1] - origin[1] - h, origin[2] - pivot[2], w, h, d);
                }
            }
            resetPose();
        }

        void resetPose() {
            part.setRotationPoint(translation[0], translation[1], translation[2]);
            part.rotateAngleX = -rotation[0] * PlaguegazerModel.RAD;
            part.rotateAngleY = rotation[1] * PlaguegazerModel.RAD;
            part.rotateAngleZ = -rotation[2] * PlaguegazerModel.RAD;
            part.heightScale = 1.0F;
        }
    }

    static final class PlaguegazerPart extends ModelRenderer {
        float heightScale = 1.0F;

        PlaguegazerPart(ModelBase model, String name) { super(model, name); }

        @Override
        public void render(float scale) {
            if (heightScale <= 0.0F) return;
            if (heightScale == 1.0F) {
                super.render(scale);
                return;
            }
            // The lid pivots sit at the eye's edges; collapsing them reveals the iris.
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

    static final class Animation {
        private final List<Track> tracks = new ArrayList<>();
        final float duration;
        private final boolean loop;

        Animation(JsonObject clip, Map<String, Bone> bones) {
            duration = clip.get("animation_length").getAsFloat();
            loop = clip.get("loop").getAsBoolean();
            if (duration <= 0.0F) throw new IllegalArgumentException("Invalid Nothic animation duration");
            for (Map.Entry<String, JsonElement> entry : clip.getAsJsonObject("bones").entrySet()) {
                Bone bone = bones.get(entry.getKey());
                if (bone == null) throw new IllegalArgumentException("Unknown animated Nothic bone " + entry.getKey());
                for (String channel : new String[] {"rotation", "position", "scale"}) {
                    JsonArray frames = new JsonArray();
                    for (JsonElement frame : entry.getValue().getAsJsonArray()) {
                        if (frame.getAsJsonObject().has(channel)) frames.add(frame);
                    }
                    if (frames.size() != 0) tracks.add(new Track(bone.part, channel, frames));
                }
            }
        }

        void apply(float seconds, float weight) {
            if (weight <= 0.0F) return;
            float time = loop ? (seconds % duration + duration) % duration : MathHelper.clamp(seconds, 0.0F, duration);
            for (Track track : tracks) track.apply(time, weight);
        }
    }

    private static final class Track {
        private final PlaguegazerPart part;
        private final String channel;
        private final float[] times;
        private final float[][] values;

        Track(PlaguegazerPart part, String channel, JsonArray frames) {
            this.part = part;
            this.channel = channel;
            times = new float[frames.size()];
            values = new float[frames.size()][];
            for (int i = 0; i < frames.size(); i++) {
                JsonObject frame = frames.get(i).getAsJsonObject();
                times[i] = frame.get("time").getAsFloat();
                values[i] = PlaguegazerModel.vector(frame.getAsJsonArray(channel));
                if (i > 0 && times[i] <= times[i - 1]) throw new IllegalArgumentException("Unordered Nothic keyframes");
            }
        }

        void apply(float time, float weight) {
            int next = 0;
            while (next < times.length - 1 && times[next] < time) next++;
            int previous = Math.max(next - 1, 0);
            float blend = next == previous ? 0.0F : MathHelper.clamp(
                    (time - times[previous]) / (times[next] - times[previous]), 0.0F, 1.0F);
            float x = interpolate(values[previous][0], values[next][0], blend);
            float y = interpolate(values[previous][1], values[next][1], blend);
            float z = interpolate(values[previous][2], values[next][2], blend);
            if ("rotation".equals(channel)) {
                part.rotateAngleX -= x * PlaguegazerModel.RAD * weight;
                part.rotateAngleY += y * PlaguegazerModel.RAD * weight;
                part.rotateAngleZ -= z * PlaguegazerModel.RAD * weight;
            } else if ("position".equals(channel)) {
                part.rotationPointX += x * weight;
                part.rotationPointY -= y * weight;
                part.rotationPointZ += z * weight;
            } else {
                part.heightScale += (y - part.heightScale) * weight;
            }
        }

        private static float interpolate(float from, float to, float blend) { return from + (to - from) * blend; }
    }
}
