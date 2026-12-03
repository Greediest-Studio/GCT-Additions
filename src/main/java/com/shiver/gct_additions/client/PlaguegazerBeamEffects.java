package com.shiver.gct_additions.client;

import com.shiver.gct_additions.common.network.PlaguegazerBeamMessage;
import java.nio.FloatBuffer;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

/** Stable world-space laser geometry, driven solely by server-approved segments. */
@SideOnly(Side.CLIENT)
public final class PlaguegazerBeamEffects {
    private static final Cache CACHE = new Cache();
    private static boolean registered;

    private PlaguegazerBeamEffects() {}

    public static void register() {
        if (registered) return;
        registered = true;
        PlaguegazerBeamMessage.installClientReceiver(PlaguegazerBeamEffects::receive);
        MinecraftForge.EVENT_BUS.register(new PlaguegazerBeamEffects());
    }

    public static void receive(PlaguegazerBeamMessage message) {
        CACHE.accept(Minecraft.getMinecraft().world, message);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) CACHE.prune(Minecraft.getMinecraft().world);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.getWorld() == CACHE.world) CACHE.clear();
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        CACHE.prune(mc.world);
        if (CACHE.states.isEmpty()) return;
        Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;
        float partial = event.getPartialTicks();
        double x = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial;
        double y = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial;
        double z = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial;
        double time = mc.world.getTotalWorldTime() + partial;
        RenderState before = new RenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(-x, -y, -z);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            GlStateManager.color(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            for (Snapshot state : CACHE.states.values()) {
                PlaguegazerBeamMessage message = state.message;
                Vec3d start = message.getStart(), end = message.getEnd();
                if (message.getPhase() == PlaguegazerBeamMessage.CHARGE) {
                    preview(start, end, time);
                    flare(start, end, 0.13D + Math.sin(time * 0.55D) * 0.025D, 0.55F);
                } else {
                    float fade = (float) Math.max(0.0D, Math.min(1.0D, state.expiresAt - time));
                    tube(start, end, 0.19D, time, 0.18F, 0.3F, 1.0F, 0.12F * fade);
                    tube(start, end, 0.10D, time + 2.0D, 0.22F, 0.72F, 1.0F, 0.35F * fade);
                    tube(start, end, 0.035D, time + 5.0D, 0.82F, 0.97F, 1.0F, 0.95F * fade);
                    flare(start, end, 0.26D, 0.9F * fade);
                }
            }
        } finally {
            before.restore();
            GlStateManager.popMatrix();
        }
    }

    private static void preview(Vec3d start, Vec3d end, double time) {
        Vec3d delta = end.subtract(start);
        double length = Math.sqrt(delta.lengthSquared());
        if (length < 0.0001D) return;
        Vec3d direction = delta.scale(1.0D / length);
        for (double d = 0; d < length; d += 0.8D) {
            tube(start.add(direction.scale(d)), start.add(direction.scale(Math.min(length, d + 0.3D))),
                    0.012D, time, 0.20F, 0.6F, 0.95F, 0.20F);
        }
    }

    private static void tube(Vec3d start, Vec3d end, double radius, double time,
            float red, float green, float blue, float alpha) {
        if (start.squareDistanceTo(end) < 0.0000001D) return;
        Vec3d[][] rings = mesh(start, end, radius, time);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int row = 0; row < rings.length - 1; row++) {
            for (int side = 0; side < 8; side++) {
                int next = (side + 1) & 7;
                vertex(buffer, rings[row][side], red, green, blue, alpha);
                vertex(buffer, rings[row][next], red, green, blue, alpha);
                vertex(buffer, rings[row + 1][next], red, green, blue, alpha);
                vertex(buffer, rings[row + 1][side], red, green, blue, alpha);
            }
        }
        Tessellator.getInstance().draw();
    }

    /** The first and last cross-sections stay at the exact collision segment endpoints. */
    static Vec3d[][] mesh(Vec3d start, Vec3d end, double radius, double time) {
        Vec3d delta = end.subtract(start);
        double length = Math.sqrt(delta.lengthSquared());
        if (length < 0.00001D) return new Vec3d[0][8];
        Vec3d forward = delta.scale(1.0D / length);
        Vec3d across = forward.crossProduct(Math.abs(forward.y) > 0.9D ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = across.crossProduct(forward).normalize();
        int segments = Math.max(1, (int) Math.ceil(length * 2.0D));
        Vec3d[][] rings = new Vec3d[segments + 1][8];
        for (int row = 0; row <= segments; row++) {
            double t = row / (double) segments;
            Vec3d center = start.add(delta.scale(t));
            double width = radius * (0.88D + Math.sin(time * 0.8D + t * 23.0D) * 0.12D);
            for (int side = 0; side < 8; side++) {
                double angle = side * Math.PI / 4.0D;
                rings[row][side] = center.add(across.scale(Math.cos(angle) * width)).add(up.scale(Math.sin(angle) * width));
            }
        }
        return rings;
    }

    private static void flare(Vec3d start, Vec3d end, double radius, float alpha) {
        Vec3d forward = end.subtract(start).normalize();
        if (forward.lengthSquared() < 0.001D) return;
        Vec3d across = forward.crossProduct(Math.abs(forward.y) > 0.9D ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = across.crossProduct(forward).normalize();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int pass = 0; pass < 2; pass++) {
            Vec3d a = (pass == 0 ? across : up).scale(radius);
            Vec3d b = (pass == 0 ? up : across).scale(radius * 0.18D);
            vertex(buffer, start.subtract(a), 0.45F, 0.85F, 1.0F, 0.0F);
            vertex(buffer, start.add(b), 0.75F, 0.97F, 1.0F, alpha);
            vertex(buffer, start.add(a), 0.45F, 0.85F, 1.0F, 0.0F);
            vertex(buffer, start.subtract(b), 0.75F, 0.97F, 1.0F, alpha);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder buffer, Vec3d position, float r, float g, float b, float a) {
        buffer.pos(position.x, position.y, position.z).color(r, g, b, a).endVertex();
    }

    static final class Cache {
        static final int MAX_BEAMS = 64;
        World world;
        final Map<Integer, Snapshot> states = new LinkedHashMap<>();

        void clear() { states.clear(); world = null; }

        void accept(World currentWorld, PlaguegazerBeamMessage message) {
            if (currentWorld != world) clear();
            if (currentWorld == null || !message.isValid() || currentWorld.provider.getDimension() != message.getDimension()) return;
            world = currentWorld;
            states.remove(message.getEntityId());
            if (message.getPhase() == PlaguegazerBeamMessage.CANCEL) return;
            if (states.size() >= MAX_BEAMS) states.remove(states.keySet().iterator().next());
            states.put(message.getEntityId(), new Snapshot(message, currentWorld.getTotalWorldTime()));
        }

        void prune(World currentWorld) {
            if (world != currentWorld || currentWorld == null) { clear(); return; }
            long time = currentWorld.getTotalWorldTime();
            Iterator<Map.Entry<Integer, Snapshot>> iterator = states.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<Integer, Snapshot> entry = iterator.next();
                Entity caster = world.getEntityByID(entry.getKey());
                if (time >= entry.getValue().expiresAt || caster == null || caster.isDead || caster.world != world) iterator.remove();
            }
        }
    }

    static final class Snapshot {
        final PlaguegazerBeamMessage message;
        final long expiresAt;
        Snapshot(PlaguegazerBeamMessage message, long time) { this.message = message; expiresAt = time + message.getLifetime(); }
    }

    /** Restore actual entry state through GlStateManager so its cached flags stay coherent. */
    private static final class RenderState {
        final int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final boolean texture;
        final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        final boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int src = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dst = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        final FloatBuffer color = GLAllocation.createDirectFloatBuffer(16);

        RenderState() {
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        }

        void restore() {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GlStateManager.depthMask(depthWrite);
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (alpha) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            if (depth) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            GlStateManager.tryBlendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            GlStateManager.color(color.get(0), color.get(1), color.get(2), color.get(3));
            GlStateManager.setActiveTexture(activeTexture);
        }
    }
}
