package com.shiver.gct_additions.client;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.render.RenderUnstableFarRealmRift;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import com.shiver.gct_additions.common.network.ArcaneDetonationMessage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Local visual effects driven by server snapshots, with no world-wide weather changes. */
@SideOnly(Side.CLIENT)
public final class ArcaneDetonationEffects {
    private static final ResourceLocation RIPPLE = new ResourceLocation(Tags.MOD_ID, "textures/effects/arcane_ripple.png");
    private static final Map<java.util.UUID, Snapshot> EVENTS = new LinkedHashMap<>();
    private static final int MAX_EVENTS = 32;
    private static World trackedWorld;
    private static boolean registered;

    private ArcaneDetonationEffects() {}

    public static void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(new ArcaneDetonationEffects());
        RenderingRegistry.registerEntityRenderingHandler(EntityUnstableFarRealmRift.class, RenderUnstableFarRealmRift::new);
        ArcaneDetonationMessage.installClientReceiver(ArcaneDetonationEffects::receive);
    }

    public static void receive(ArcaneDetonationMessage message) {
        World world = Minecraft.getMinecraft().world;
        if (world == null || world.provider.getDimension() != message.getDimension()) return;
        if (trackedWorld != world) {
            EVENTS.clear();
            trackedWorld = world;
        }
        if (message.isCancelled()) {
            EVENTS.remove(message.getEventId());
            return;
        }
        Snapshot previous = EVENTS.get(message.getEventId());
        if (previous == null) {
            if (EVENTS.size() >= MAX_EVENTS) EVENTS.remove(EVENTS.keySet().iterator().next());
            EVENTS.put(message.getEventId(), new Snapshot(message, world.getTotalWorldTime()));
        } else {
            previous.update(message, world.getTotalWorldTime());
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || world != trackedWorld) {
            EVENTS.clear();
            trackedWorld = world;
            return;
        }
        if (mc.player == null || mc.isGamePaused()) return;
        long now = world.getTotalWorldTime();
        Iterator<Snapshot> iterator = EVENTS.values().iterator();
        while (iterator.hasNext()) {
            Snapshot state = iterator.next();
            ArcaneDetonationMessage message = state.message;
            double elapsed = now - message.getDetonateTime();
            if (message.getDimension() != world.provider.getDimension()
                    || elapsed > message.getDuration() + 160 && now - state.receivedAt > 100) {
                iterator.remove();
                continue;
            }
            if (state.lastParticleTick == now) continue;
            state.lastParticleTick = now;
            BlockPos center = message.getCenter();
            double distance = mc.player.getDistanceSq(center);
            if (!message.isWaveOnly() && elapsed < 0.0D && now >= message.getStartTime() && distance < 80.0D * 80.0D) {
                chargeParticles(world, state, now, mc.gameSettings.particleSetting);
            } else if (!message.isWaveOnly() && elapsed >= 0.0D && elapsed <= 8.0D && !state.burstPlayed && distance < 144.0D * 144.0D) {
                state.burstPlayed = true;
                explosionParticles(world, center, mc.gameSettings.particleSetting);
            } else if ((message.hasPlague() || message.isWaveOnly()) && elapsed >= 0.0D && elapsed < message.getDuration() + 80) {
                waveParticles(world, state, now, mc.gameSettings.particleSetting);
            }
        }
    }

    private static void chargeParticles(World world, Snapshot event, long now, int setting) {
        double charge = charge(event.message, now);
        BlockPos center = event.message.getCenter();
        int count = setting == 2 ? 1 : 2 + (int) (charge * 7.0D) / (setting + 1);
        for (int i = 0; i < count; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double radius = 1.4D + world.rand.nextDouble() * (3.0D + charge * 3.0D);
            Vec3d point = new Vec3d(center.getX() + 0.5D + Math.cos(angle) * radius,
                    center.getY() + 0.6D + world.rand.nextDouble() * 3.5D,
                    center.getZ() + 0.5D + Math.sin(angle) * radius);
            Vec3d velocity = new Vec3d(center).add(0.5D, 0.7D, 0.5D).subtract(point).scale(0.055D + charge * 0.035D);
            Minecraft.getMinecraft().effectRenderer.addEffect(new Mote(world, point, velocity,
                    i % 4 == 0 ? 0.75F : 0.17F, i % 4 == 0 ? 0.4F : 0.68F, 1.0F, 15, 0.11F));
        }
    }

    private static void explosionParticles(World world, BlockPos center, int setting) {
        int count = setting == 2 ? 18 : 100 / (setting + 1);
        for (int i = 0; i < count; i++) {
            Vec3d velocity = new Vec3d(world.rand.nextGaussian(), world.rand.nextGaussian() * 0.7D,
                    world.rand.nextGaussian()).normalize().scale(0.25D + world.rand.nextDouble() * 0.7D);
            Minecraft.getMinecraft().effectRenderer.addEffect(new Mote(world,
                    new Vec3d(center).add(0.5D, 0.8D, 0.5D), velocity, i % 3 == 0 ? 0.95F : 0.25F,
                    i % 3 == 0 ? 0.98F : 0.72F, 1.0F, 35 + world.rand.nextInt(25), 0.28F));
        }
    }

    private static void waveParticles(World world, Snapshot state, long now, int setting) {
        Minecraft mc = Minecraft.getMinecraft();
        double radius = state.radius(now);
        BlockPos center = state.message.getCenter();
        double dx = mc.player.posX - center.getX() - 0.5D;
        double dz = mc.player.posZ - center.getZ() - 0.5D;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (Math.abs(distance - radius) > 48.0D || radius < 1.0D) return;
        int count = setting == 2 ? 1 : 4;
        double playerAngle = Math.atan2(dz, dx);
        for (int i = 0; i < count; i++) {
            double angle = playerAngle + (world.rand.nextDouble() - 0.5D) * Math.min(2.0D, 70.0D / radius);
            double x = center.getX() + 0.5D + Math.cos(angle) * radius;
            double z = center.getZ() + 0.5D + Math.sin(angle) * radius;
            BlockPos point = new BlockPos(x, 80, z);
            if (!world.isBlockLoaded(point)) continue;
            double y = world.getHeight(point).getY() + 0.05D;
            Minecraft.getMinecraft().effectRenderer.addEffect(new Mote(world, new Vec3d(x, y, z),
                    new Vec3d(0, 0.025D + world.rand.nextDouble() * 0.025D, 0),
                    0.24F, 0.7F, 1.0F, 24, 0.18F));
        }
    }

    @SubscribeEvent
    public void renderWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world != trackedWorld || EVENTS.isEmpty()) return;
        Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;
        float partial = event.getPartialTicks();
        double cx = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial;
        double cy = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial;
        double cz = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial;
        double time = mc.world.getTotalWorldTime() + partial;
        float oldLightX = OpenGlHelper.lastBrightnessX;
        float oldLightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        GlStateManager.translate(-cx, -cy, -cz);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        mc.getTextureManager().bindTexture(RIPPLE);
        try {
            for (Snapshot state : EVENTS.values()) {
                ArcaneDetonationMessage message = state.message;
                double age = time - message.getDetonateTime();
                double x = message.getCenter().getX() + 0.5D;
                double y = message.getCenter().getY() + 0.6D;
                double z = message.getCenter().getZ() + 0.5D;
                double distance = Math.hypot(x - cx, z - cz);
                if (!message.isWaveOnly() && age < 0.0D && time >= message.getStartTime() && distance < 96.0D) {
                    double charge = charge(message, time);
                    double collapse = age > -40.0D ? Math.max(0.12D, -age / 40.0D) : 1.0D;
                    for (int ring = 0; ring < 3; ring++) {
                        flatRing(x, y - 0.45D + ring * 0.38D, z, (1.1D + ring * 0.6D + charge * 1.6D) * collapse,
                                0.08D + charge * 0.05D, time * (ring % 2 == 0 ? 0.018D : -0.012D),
                                ring == 1 ? 0.62F : 0.2F, ring == 1 ? 0.34F : 0.68F, 1.0F,
                                (float) (0.3D + charge * 0.32D));
                    }
                } else if (!message.isWaveOnly() && age >= 0.0D && age < 65.0D && distance < 192.0D) {
                    float fade = (float) (1.0D - age / 65.0D);
                    flatRing(x, y + 0.3D, z, 0.5D + age * 1.25D, 1.2D + age * 0.025D,
                            0.0D, 0.75F, 0.95F, 1.0F, fade * 0.65F);
                    if (age < 44.0D) burstColumn(x, y, z, age, fade);
                }
                if ((message.hasPlague() || message.isWaveOnly()) && age >= 0.0D && age <= message.getDuration() + 60) {
                    double radius = state.radius(time);
                    if (radius > 1.0D && Math.abs(distance - radius) < 112.0D) groundWave(mc.world, state, radius, time, cx, cz);
                }
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldLightX, oldLightY);
            GlStateManager.depthMask(true);
            GlStateManager.enableAlpha();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    private static void groundWave(World world, Snapshot state, double radius, double time, double cameraX, double cameraZ) {
        double x = state.message.getCenter().getX() + 0.5D;
        double z = state.message.getCenter().getZ() + 0.5D;
        double start = Math.atan2(cameraZ - z, cameraX - x);
        double extent = Math.min(Math.PI, 100.0D / Math.max(1.0D, radius));
        int segments = Math.min(96, Math.max(24, (int) (extent * radius / 2.0D)));
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < segments; i++) {
            double a = start - extent + extent * 2.0D * i / segments;
            double b = start - extent + extent * 2.0D * (i + 1) / segments;
            double ax = x + Math.cos(a) * radius;
            double az = z + Math.sin(a) * radius;
            double bx = x + Math.cos(b) * radius;
            double bz = z + Math.sin(b) * radius;
            BlockPos ap = new BlockPos(ax, 80, az);
            BlockPos bp = new BlockPos(bx, 80, bz);
            if (!world.isBlockLoaded(ap) || !world.isBlockLoaded(bp)) continue;
            double ay = world.getHeight(ap).getY() + 0.08D;
            double by = world.getHeight(bp).getY() + 0.08D;
            if (Math.abs(ay - by) > 8.0D) continue;
            double width = 1.6D + Math.sin(time / 9.0D + i * 0.6D) * 0.22D;
            double u = time / 140.0D + i * 0.4D;
            vertex(buffer, ax, ay, az, u, 0.0D, 0.25F, 0.74F, 1.0F, 0.45F);
            vertex(buffer, bx, by, bz, u + 0.4D, 0.0D, 0.25F, 0.74F, 1.0F, 0.45F);
            vertex(buffer, bx - Math.cos(b) * width, by + 0.04D, bz - Math.sin(b) * width, u + 0.4D, 1.0D,
                    0.5F, 0.28F, 0.95F, 0.05F);
            vertex(buffer, ax - Math.cos(a) * width, ay + 0.04D, az - Math.sin(a) * width, u, 1.0D,
                    0.5F, 0.28F, 0.95F, 0.05F);
        }
        Tessellator.getInstance().draw();
    }

    private static void flatRing(double x, double y, double z, double radius, double width, double rotation,
            float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < 80; i++) {
            double a = i * Math.PI / 40.0D + rotation;
            double b = (i + 1) * Math.PI / 40.0D + rotation;
            double u = i / 10.0D;
            vertex(buffer, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, u, 0.0D, red, green, blue, alpha);
            vertex(buffer, x + Math.cos(b) * radius, y, z + Math.sin(b) * radius, u + 0.1D, 0.0D, red, green, blue, alpha);
            vertex(buffer, x + Math.cos(b) * (radius + width), y, z + Math.sin(b) * (radius + width), u + 0.1D, 1.0D, red, green, blue, alpha);
            vertex(buffer, x + Math.cos(a) * (radius + width), y, z + Math.sin(a) * (radius + width), u, 1.0D, red, green, blue, alpha);
        }
        Tessellator.getInstance().draw();
    }

    private static void burstColumn(double x, double y, double z, double age, float fade) {
        double height = Math.min(52.0D, age * 3.5D + 2.0D);
        double half = Math.max(0.1D, 2.2D * (1.0D - age / 44.0D));
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int axis = 0; axis < 2; axis++) {
            double dx = axis == 0 ? half : 0.0D;
            double dz = axis == 1 ? half : 0.0D;
            vertex(buffer, x - dx, y - 1.0D, z - dz, 0, 0, 0.65F, 0.85F, 1.0F, fade * 0.75F);
            vertex(buffer, x + dx, y - 1.0D, z + dz, 1, 0, 0.65F, 0.85F, 1.0F, fade * 0.75F);
            vertex(buffer, x + dx * 0.25D, y + height, z + dz * 0.25D, 1, 1, 0.35F, 0.45F, 1.0F, 0.0F);
            vertex(buffer, x - dx * 0.25D, y + height, z - dz * 0.25D, 0, 1, 0.35F, 0.45F, 1.0F, 0.0F);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z, double u, double v,
            float red, float green, float blue, float alpha) {
        buffer.pos(x, y, z).tex(u, v).color(red, green, blue, alpha).endVertex();
    }

    @SubscribeEvent
    public void fog(EntityViewRenderEvent.FogColors event) {
        double strength = atmosphere(event.getEntity(), Minecraft.getMinecraft().getRenderPartialTicks());
        if (strength <= 0.0D) return;
        event.setRed((float) (event.getRed() * (1.0D - strength * 0.65D) + strength * 0.025D));
        event.setGreen((float) (event.getGreen() * (1.0D - strength * 0.65D) + strength * 0.045D));
        event.setBlue((float) (event.getBlue() * (1.0D - strength * 0.45D) + strength * 0.085D));
    }

    @SubscribeEvent
    public void camera(EntityViewRenderEvent.CameraSetup event) {
        Entity camera = event.getEntity();
        if (camera == null || camera.world != trackedWorld) return;
        double time = camera.world.getTotalWorldTime() + Minecraft.getMinecraft().getRenderPartialTicks();
        double strength = 0.0D;
        for (Snapshot state : EVENTS.values()) {
            if (state.message.isWaveOnly()) continue;
            double distance = camera.getDistanceSq(state.message.getCenter());
            double age = time - state.message.getDetonateTime();
            double proximity = Math.max(0.0D, 1.0D - Math.sqrt(distance) / 96.0D);
            if (age > -45.0D && age < 24.0D) {
                double peak = age < 0.0D ? (age + 45.0D) / 90.0D : 1.0D - age / 24.0D;
                strength = Math.max(strength, proximity * peak);
            }
        }
        if (strength > 0.0D) {
            event.setRoll(event.getRoll() + (float) (Math.sin(time * 1.5D) * strength * 0.65D));
            event.setPitch(event.getPitch() + (float) (Math.sin(time * 1.8D) * strength * 0.22D));
        }
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world != trackedWorld) return;
        double time = mc.world.getTotalWorldTime() + event.getPartialTicks();
        double flash = 0.0D;
        for (Snapshot state : EVENTS.values()) {
            if (state.message.isWaveOnly()) continue;
            double age = time - state.message.getDetonateTime();
            if (age >= 0.0D && age < 12.0D) {
                double proximity = Math.max(0.0D, 1.0D - mc.player.getDistance(state.message.getCenter().getX() + 0.5D,
                        state.message.getCenter().getY() + 0.5D, state.message.getCenter().getZ() + 0.5D) / 128.0D);
                flash = Math.max(flash, 0.24D * proximity * (1.0D - age / 12.0D));
            }
        }
        if (flash > 0.005D) {
            Gui.drawRect(0, 0, event.getResolution().getScaledWidth(), event.getResolution().getScaledHeight(),
                    ((int) (flash * 255.0D) << 24) | 0xD5F5FF);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static double atmosphere(Entity camera, float partial) {
        if (camera == null || camera.world != trackedWorld) return 0.0D;
        double strength = 0.0D;
        double time = camera.world.getTotalWorldTime() + partial;
        for (Snapshot state : EVENTS.values()) {
            ArcaneDetonationMessage message = state.message;
            if (message.isWaveOnly()) continue;
            double age = time - message.getDetonateTime();
            double distance = camera.getDistance(message.getCenter().getX() + 0.5D,
                    message.getCenter().getY() + 0.5D, message.getCenter().getZ() + 0.5D);
            double proximity = Math.max(0.0D, 1.0D - distance / 112.0D);
            if (age < 0.0D && time >= message.getStartTime()) {
                strength = Math.max(strength, charge(message, time) * proximity * 0.8D);
            } else if (age >= 0.0D && age < 100.0D) {
                strength = Math.max(strength, (1.0D - age / 100.0D) * proximity * 0.6D);
            }
        }
        return strength;
    }

    private static double charge(ArcaneDetonationMessage message, double time) {
        return MathHelper.clamp((time - message.getStartTime()) / Math.max(1L, message.getDetonateTime() - message.getStartTime()),
                0.0D, 1.0D);
    }

    private static final class Snapshot {
        private ArcaneDetonationMessage message;
        private long receivedAt;
        private long lastParticleTick = Long.MIN_VALUE;
        private boolean burstPlayed;
        private double previousRadius;

        private Snapshot(ArcaneDetonationMessage message, long now) {
            this.message = message;
            receivedAt = now;
            previousRadius = targetRadius(now);
        }

        private void update(ArcaneDetonationMessage next, long now) {
            previousRadius = radius(now);
            message = next;
            receivedAt = now;
        }

        private double targetRadius(double time) {
            return message.getWaveRadius() >= 0.0F ? message.getWaveRadius()
                    : message.getRadius() * MathHelper.clamp((time - message.getDetonateTime()) / message.getDuration(), 0.0D, 1.0D);
        }

        private double radius(double time) {
            if (message.getWaveRadius() < 0.0F) return targetRadius(time);
            double fraction = MathHelper.clamp((time - receivedAt) / 20.0D, 0.0D, 1.0D);
            return previousRadius + (targetRadius(time) - previousRadius) * fraction;
        }
    }

    private static final class Mote extends Particle {
        private final float initialScale;

        private Mote(World world, Vec3d point, Vec3d velocity, float red, float green, float blue, int age, float scale) {
            super(world, point.x, point.y, point.z);
            motionX = velocity.x;
            motionY = velocity.y;
            motionZ = velocity.z;
            particleRed = red;
            particleGreen = green;
            particleBlue = blue;
            particleMaxAge = age;
            particleScale = initialScale = scale;
            setParticleTextureIndex(0);
            canCollide = false;
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            motionX *= 0.97D;
            motionY *= 0.97D;
            motionZ *= 0.97D;
            float life = particleAge / (float) particleMaxAge;
            particleAlpha = Math.max(0.0F, (1.0F - life) * 0.9F);
            particleScale = initialScale * (1.0F - life * 0.65F);
        }

        @Override
        public int getBrightnessForRender(float partialTick) { return 0x00F000F0; }
    }
}
