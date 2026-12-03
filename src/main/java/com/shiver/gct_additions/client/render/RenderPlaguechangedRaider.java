package com.shiver.gct_additions.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityPlaguechangedRaider;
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
public final class RenderPlaguechangedRaider extends RenderLiving<EntityPlaguechangedRaider> {
    private static final ResourceLocation SKIN = new ResourceLocation(Tags.MOD_ID,
            "textures/entity/plaguechanged_raider.png");
    private static final ResourceLocation GLOW = new ResourceLocation(Tags.MOD_ID,
            "textures/entity/plaguechanged_raider_glow.png");

    public RenderPlaguechangedRaider(RenderManager manager) {
        super(manager, new RaiderModel(), 0.4F);
        addLayer(new GlowLayer());
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityPlaguechangedRaider entity) {
        return SKIN;
    }

    private final class GlowLayer implements LayerRenderer<EntityPlaguechangedRaider> {
        @Override
        public void doRenderLayer(EntityPlaguechangedRaider entity, float limbSwing, float limbSwingAmount,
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

    static final class RaiderModel extends ModelBase {
        private static final float RAD = (float) Math.PI / 180.0F;
        final Map<String, Bone> bones = new LinkedHashMap<>();
        final Map<String, Animation> clips = new LinkedHashMap<>();
        private final Bone body;
        private final Bone head;

        RaiderModel() { this(loadModel()); }

        RaiderModel(JsonObject data) {
            textureWidth = data.has("texture_width") ? data.get("texture_width").getAsInt() : 256;
            textureHeight = data.has("texture_height") ? data.get("texture_height").getAsInt() : 256;
            for (JsonElement entry : data.getAsJsonArray("bones")) {
                JsonObject definition = entry.getAsJsonObject();
                String name = definition.get("name").getAsString();
                if (bones.containsKey(name)) throw new IllegalArgumentException("Duplicate Plaguechanged Raider bone " + name);
                Bone parent = null;
                if (definition.has("parent")) {
                    String parentName = definition.get("parent").getAsString();
                    parent = bones.get(parentName);
                    if (parent == null) throw new IllegalArgumentException("Missing Plaguechanged Raider parent " + parentName);
                }
                bones.put(name, new Bone(this, name, definition, parent));
            }
            body = bones.get("body");
            head = bones.get("head");
            if (body == null || head == null) throw new IllegalArgumentException("Incomplete Plaguechanged Raider rig");
            for (JsonElement entry : data.getAsJsonArray("animations")) {
                JsonObject definition = entry.getAsJsonObject();
                clips.put(definition.get("name").getAsString(), new Animation(definition, bones));
            }
            if (!clips.containsKey("idle") || !clips.containsKey("walk") || !clips.containsKey("melee") || !clips.containsKey("dash")) {
                throw new IllegalArgumentException("Missing Plaguechanged Raider idle, walk, melee or dash animation");
            }
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw,
                float pitch, float scale, Entity entity) {
            for (Bone bone : bones.values()) bone.resetPose();
            EntityPlaguechangedRaider raider = entity instanceof EntityPlaguechangedRaider
                    ? (EntityPlaguechangedRaider) entity : null;
            int dashRemaining = raider == null ? 0 : raider.getDashTicks();
            int meleeRemaining = raider == null ? 0 : raider.getMeleeTicks();
            float partialTicks = MathHelper.clamp(age - entity.ticksExisted, 0.0F, 1.0F);
            if (dashRemaining > 0) {
                float elapsed = EntityPlaguechangedRaider.DASH_ANIMATION_TICKS - dashRemaining + partialTicks;
                clips.get("dash").apply(elapsed / 20.0F, 1.0F);
            } else if (meleeRemaining > 0) {
                float elapsed = EntityPlaguechangedRaider.MELEE_ANIMATION_TICKS - meleeRemaining + partialTicks;
                clips.get("melee").apply(elapsed / 20.0F, 1.0F);
            } else {
                float seconds = age / 20.0F + (entity.getEntityId() & 15) * 0.17F;
                float movement = MathHelper.clamp(limbSwingAmount * 3.0F, 0.0F, 1.0F);
                clips.get("idle").apply(seconds, 1.0F - movement);
                Animation walking = clips.get("walk");
                // The phase follows distance travelled, rather than wall-clock time.
                walking.apply(limbSwing * 0.6662F / ((float) Math.PI * 2.0F) * walking.duration, movement);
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
            String path = "/assets/" + Tags.MOD_ID + "/models/entity/plaguechanged_raider.json";
            try (InputStream stream = RaiderModel.class.getResourceAsStream(path)) {
                if (stream == null) throw new IllegalStateException("Missing Plaguechanged Raider model " + path);
                return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) {
                throw new IllegalStateException("Could not load Plaguechanged Raider model", e);
            }
        }

        private static float[] vector(JsonArray data) {
            return new float[] {data.get(0).getAsFloat(), data.get(1).getAsFloat(), data.get(2).getAsFloat()};
        }
    }

    static final class Bone {
        final RaiderPart part;
        final float[] pivot;
        final float[] translation;
        final float[] rotation;

        Bone(ModelBase model, String name, JsonObject definition, Bone parent) {
            part = new RaiderPart(model, name);
            pivot = RaiderModel.vector(definition.getAsJsonArray("pivot"));
            float[] parentPivot = parent == null ? new float[] {0, 24, 0} : parent.pivot;
            translation = new float[] {pivot[0] - parentPivot[0], parentPivot[1] - pivot[1], pivot[2] - parentPivot[2]};
            rotation = definition.has("rotation") ? RaiderModel.vector(definition.getAsJsonArray("rotation")) : new float[3];
            if (parent != null) parent.part.addChild(part);
            if (definition.has("cubes")) {
                for (JsonElement entry : definition.getAsJsonArray("cubes")) {
                    JsonObject cube = entry.getAsJsonObject();
                    float[] origin = RaiderModel.vector(cube.getAsJsonArray("origin"));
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
            part.rotateAngleX = -rotation[0] * RaiderModel.RAD;
            part.rotateAngleY = rotation[1] * RaiderModel.RAD;
            part.rotateAngleZ = -rotation[2] * RaiderModel.RAD;
            part.heightScale = 1.0F;
        }
    }

    static final class RaiderPart extends ModelRenderer {
        float heightScale = 1.0F;

        RaiderPart(ModelBase model, String name) { super(model, name); }

        @Override
        public void render(float scale) {
            if (heightScale <= 0.0F) return;
            if (heightScale == 1.0F) {
                super.render(scale);
                return;
            }
            // Scale around this part's pivot without scaling its parent or sibling bones.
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
            if (duration <= 0.0F) throw new IllegalArgumentException("Invalid Plaguechanged Raider animation duration");
            for (Map.Entry<String, JsonElement> entry : clip.getAsJsonObject("bones").entrySet()) {
                Bone bone = bones.get(entry.getKey());
                if (bone == null) throw new IllegalArgumentException("Unknown animated Plaguechanged Raider bone " + entry.getKey());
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
        private final RaiderPart part;
        private final String channel;
        private final float[] times;
        private final float[][] values;

        Track(RaiderPart part, String channel, JsonArray frames) {
            this.part = part;
            this.channel = channel;
            times = new float[frames.size()];
            values = new float[frames.size()][];
            for (int i = 0; i < frames.size(); i++) {
                JsonObject frame = frames.get(i).getAsJsonObject();
                times[i] = frame.get("time").getAsFloat();
                values[i] = RaiderModel.vector(frame.getAsJsonArray(channel));
                if (i > 0 && times[i] <= times[i - 1]) throw new IllegalArgumentException("Unordered Plaguechanged Raider keyframes");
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
                part.rotateAngleX -= x * RaiderModel.RAD * weight;
                part.rotateAngleY += y * RaiderModel.RAD * weight;
                part.rotateAngleZ -= z * RaiderModel.RAD * weight;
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
