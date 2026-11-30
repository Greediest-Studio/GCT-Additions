package com.shiver.gct_additions.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.starland.StarlandEntities;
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
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Tags.MOD_ID)
public final class StarlandRenderers {
    private StarlandRenderers() {}

    public static void register() {
        register(StarlandEntities.Dragonfly.class, "starland_dragonfly", 0.22F);
        register(StarlandEntities.Wanderer.class, "starland_wanderer", 0.42F);
        register(StarlandEntities.Guardian.class, "starland_guardian", 0.55F);
        register(StarlandEntities.Wizard.class, "starland_wizard", 0.45F);
        register(StarlandEntities.Golem.class, "aeronous_golem", 0.75F);
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(StarlandEntities.AERONOUS_SHARD, 0,
                new ModelResourceLocation(StarlandEntities.AERONOUS_SHARD.getRegistryName(), "inventory"));
    }

    private static <T extends EntityLiving> void register(Class<T> type, String name, float shadow) {
        RenderingRegistry.registerEntityRenderingHandler(type, manager -> new StarlandRenderer<T>(manager, name, shadow));
    }

    private static final class StarlandRenderer<T extends EntityLiving> extends RenderLiving<T> {
        private final ResourceLocation skin;

        StarlandRenderer(RenderManager manager, String name, float shadow) {
            super(manager, new StarlandModel(name), shadow);
            skin = new ResourceLocation(Tags.MOD_ID, "textures/entity/" + name + ".png");
        }

        @Override
        protected ResourceLocation getEntityTexture(T entity) {
            return skin;
        }
    }

    private static final class StarlandModel extends ModelBase {
        private static final float DEG_TO_RAD = (float) (Math.PI / 180);
        private final Map<String, Bone> bones = new LinkedHashMap<>();
        private final Animation movement;
        private final Animation action;
        private final boolean flight;

        StarlandModel(String name) {
            textureWidth = 128;
            textureHeight = 128;
            String path = "/assets/" + Tags.MOD_ID + "/starland/entity/" + name + ".json";
            JsonObject model;
            try (InputStream stream = StarlandRenderers.class.getResourceAsStream(path)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing Starland entity model " + path);
                }
                model = new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to read Starland entity model " + path, e);
            }
            for (JsonElement entry : model.getAsJsonArray("bones")) {
                JsonObject boneData = entry.getAsJsonObject();
                float[] pivot = vector(boneData.getAsJsonArray("pivot"));
                String boneName = boneData.get("name").getAsString();
                ModelRenderer part = new ModelRenderer(this, boneName);
                Bone bone = new Bone(part, pivot);
                for (JsonElement box : boneData.getAsJsonArray("cubes")) {
                    JsonObject cube = box.getAsJsonObject();
                    float[] pos = vector(cube.getAsJsonArray("origin"));
                    float[] size = vector(cube.getAsJsonArray("size"));
                    JsonArray uv = cube.getAsJsonArray("uv");
                    part.setTextureOffset(uv.get(0).getAsInt(), uv.get(1).getAsInt());
                    part.addBox(pos[0] - pivot[0], pivot[1] - pos[1] - size[1], pos[2] - pivot[2],
                            (int) size[0], (int) size[1], (int) size[2]);
                }
                bones.put(boneName, bone);
            }
            JsonArray clips = model.getAsJsonArray("animations");
            JsonObject movingClip = clips.get(0).getAsJsonObject();
            movement = new Animation(movingClip);
            action = clips.size() > 1 ? new Animation(clips.get(1).getAsJsonObject()) : null;
            flight = "flight".equals(movingClip.get("name").getAsString());
        }

        @Override
        public void render(Entity entity, float limbSwing, float limbSwingAmount, float age,
                float yaw, float pitch, float scale) {
            for (Bone bone : bones.values()) {
                bone.reset();
            }
            if (flight) {
                movement.apply(age / 20, 1.0F, bones);
            } else {
                movement.apply(limbSwing * 0.105F, Math.min(1, limbSwingAmount), bones);
            }
            if (action != null && swingProgress > 0) {
                action.apply(swingProgress * action.length, 1.0F, bones);
            }
            ModelRenderer head = bones.get("head").part;
            head.rotateAngleX += pitch * DEG_TO_RAD;
            head.rotateAngleY += yaw * DEG_TO_RAD;
            for (Bone bone : bones.values()) {
                bone.part.render(scale);
            }
        }
    }

    private static final class Bone {
        final ModelRenderer part;
        final float[] pivot;

        Bone(ModelRenderer part, float[] pivot) {
            this.part = part;
            this.pivot = pivot;
        }

        void reset() {
            part.setRotationPoint(pivot[0], 24 - pivot[1], pivot[2]);
            part.rotateAngleX = 0;
            part.rotateAngleY = 0;
            part.rotateAngleZ = 0;
        }
    }

    private static final class Animation {
        final float length;
        final boolean loop;
        final Map<String, List<Frame>> tracks = new LinkedHashMap<>();

        Animation(JsonObject animation) {
            length = animation.get("animation_length").getAsFloat();
            loop = animation.get("loop").getAsBoolean();
            for (Map.Entry<String, JsonElement> entry : animation.getAsJsonObject("bones").entrySet()) {
                List<Frame> track = new ArrayList<>();
                for (JsonElement key : entry.getValue().getAsJsonArray()) {
                    track.add(new Frame(key.getAsJsonObject()));
                }
                tracks.put(entry.getKey(), track);
            }
        }

        void apply(float time, float weight, Map<String, Bone> bones) {
            float t = loop ? time % length : MathHelper.clamp(time, 0, length);
            for (Map.Entry<String, List<Frame>> entry : tracks.entrySet()) {
                ModelRenderer part = bones.get(entry.getKey()).part;
                List<Frame> frames = entry.getValue();
                Frame first = frames.get(0);
                Frame next = first;
                for (int i = 1; i < frames.size(); i++) {
                    next = frames.get(i);
                    if (t <= next.time) {
                        break;
                    }
                    first = next;
                }
                float blend = first == next ? 0 : MathHelper.clamp((t - first.time) / (next.time - first.time), 0, 1);
                float x = lerp(first.xyz[0], next.xyz[0], blend) * weight;
                float y = lerp(first.xyz[1], next.xyz[1], blend) * weight;
                float z = lerp(first.xyz[2], next.xyz[2], blend) * weight;
                if (first.rotation) {
                    part.rotateAngleX += x * StarlandModel.DEG_TO_RAD;
                    part.rotateAngleY -= y * StarlandModel.DEG_TO_RAD;
                    part.rotateAngleZ -= z * StarlandModel.DEG_TO_RAD;
                } else {
                    part.rotationPointX += x;
                    part.rotationPointY -= y;
                    part.rotationPointZ += z;
                }
            }
        }
    }

    private static final class Frame {
        final float time;
        final boolean rotation;
        final float[] xyz;

        Frame(JsonObject frame) {
            time = frame.get("time").getAsFloat();
            rotation = frame.has("rotation");
            xyz = vector(frame.getAsJsonArray(rotation ? "rotation" : "position"));
        }
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    private static float[] vector(JsonArray data) {
        return new float[] { data.get(0).getAsFloat(), data.get(1).getAsFloat(), data.get(2).getAsFloat() };
    }
}
