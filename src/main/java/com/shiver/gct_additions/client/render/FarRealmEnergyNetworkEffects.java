package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.network.FarRealmEnergyTransferMessage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A temporary visual cache; the transmitter remains the sole owner of saved bindings. */
@SideOnly(Side.CLIENT)
public final class FarRealmEnergyNetworkEffects {
    private static final Map<String, Pulse> PULSES = new LinkedHashMap<>(16, 0.75F, true);
    private static final int MAX_PULSES = 4096;
    private static World trackedWorld;
    private static boolean registered;

    private FarRealmEnergyNetworkEffects() {}

    public static void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(new FarRealmEnergyNetworkEffects());
        FarRealmEnergyTransferMessage.installClientReceiver(FarRealmEnergyNetworkEffects::receive);
    }

    public static void receive(FarRealmEnergyTransferMessage message) {
        World world = Minecraft.getMinecraft().world;
        if (world == null || world.provider.getDimension() != message.getDimension()) return;
        if (trackedWorld != world) { PULSES.clear(); trackedWorld = world; }
        String key = message.getSourceKey();
        if (!message.isActive()) { PULSES.remove(key); return; }
        if (!PULSES.containsKey(key) && PULSES.size() >= MAX_PULSES) PULSES.remove(PULSES.keySet().iterator().next());
        PULSES.put(key, new Pulse(message, world.getTotalWorldTime()));
    }

    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        World world = Minecraft.getMinecraft().world;
        if (world == null || world != trackedWorld) { PULSES.clear(); trackedWorld = world; return; }
        long now = world.getTotalWorldTime();
        Iterator<Pulse> iterator = PULSES.values().iterator();
        while (iterator.hasNext()) if (now - iterator.next().receivedAt > 25) iterator.remove();
    }

    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity camera = mc.getRenderViewEntity();
        if (camera == null || mc.world == null || mc.world != trackedWorld || PULSES.isEmpty()) return;
        float partial = event.getPartialTicks();
        Vec3d eye = new Vec3d(camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial,
                camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial,
                camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial);
        double time = mc.world.getTotalWorldTime() + partial;
        FarRealmRenderState before = new FarRealmRenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.disableLighting();
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            for (Pulse pulse : PULSES.values()) {
                double age = time - pulse.receivedAt;
                if (age < -1 || age > 25) continue;
                float fade = (float) Math.max(0, 1 - Math.max(0, age - 10) / 15);
                drawPackets(pulse.message.getStart().subtract(eye), pulse.message.getEnd().subtract(eye), time, fade);
            }
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }

    /** Exact geometry, palette, layer sizes and travel cycle used by the portal energy extractor. */
    static void drawPackets(Vec3d start, Vec3d end, double time, float fade) {
        for (int i = 0; i < 3; i++) {
            double progress = time / 30.0D + i / 3.0D;
            progress -= Math.floor(progress);
            RenderFarRealmEnergyExtractor.pulse(start, end, progress, 0.105D, 0.72F, 0.035F, 0.14F, fade * 0.15F);
            RenderFarRealmEnergyExtractor.pulse(start, end, progress, 0.038D, 1, 0.12F, 0.2F, fade * 0.9F);
            RenderFarRealmEnergyExtractor.pulse(start, end, progress, 0.012D, 1, 0.72F, 0.69F, fade);
        }
    }

    private static final class Pulse {
        final FarRealmEnergyTransferMessage message;
        final long receivedAt;
        Pulse(FarRealmEnergyTransferMessage message, long receivedAt) { this.message = message; this.receivedAt = receivedAt; }
    }
}
