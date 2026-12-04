package com.shiver.gct_additions.client;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityPlaguechangedMaw;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Client-only fire geometry; original burn state is restored before any game tick. */
@SideOnly(Side.CLIENT)
public final class BluefireRendering {
    public static final ResourceLocation FIRE_0 = new ResourceLocation(Tags.MOD_ID, "blocks/blue_fire");
    public static final ResourceLocation FIRE_1 = new ResourceLocation(Tags.MOD_ID, "blocks/blue_fire_layer_1");
    private static boolean registered;
    private static final Field FIRE_COUNTER = findField(Entity.class, "fire", "field_190534_ay");
    private static final Field OUTLINES = findField(Render.class, "renderOutlines", "field_188301_f");
    private static final DataParameter<Byte> ENTITY_FLAGS = entityFlags();
    private final Map<EntityLivingBase, BurnSnapshot> suppressed = new IdentityHashMap<>();

    private BluefireRendering() {}

    public static void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(new BluefireRendering());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        event.getMap().registerSprite(FIRE_0);
        event.getMap().registerSprite(FIRE_1);
    }

    @SuppressWarnings("unchecked")
    private static DataParameter<Byte> entityFlags() {
        try {
            return (DataParameter<Byte>) findField(Entity.class, "FLAGS", "field_184240_ax").get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read client entity fire flag", e);
        }
    }

    private static Field findField(Class<?> type, String mappedName, String runtimeName) {
        for (String name : new String[] { mappedName, runtimeName }) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // The development names and Forge runtime names are both supported.
            }
        }
        throw new IllegalStateException("Cannot locate bluefire render field " + type.getName() + "." + runtimeName);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void beginFrame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        restoreBurnState();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !mc.world.isRemote) return;
        for (Entity entity : mc.world.loadedEntityList) {
            if (entity instanceof EntityLivingBase) suppressOrdinaryFire((EntityLivingBase) entity);
        }
        suppressOrdinaryFire(mc.player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void endFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) restoreBurnState();
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) restoreBurnState();
    }

    void suppressOrdinaryFire(EntityLivingBase entity) {
        if (!hasBluefire(entity) || entity.world == null || !entity.world.isRemote || suppressed.containsKey(entity)) return;
        try {
            int counter = FIRE_COUNTER.getInt(entity);
            byte flags = entity.getDataManager().get(ENTITY_FLAGS);
            if (counter <= 0 && (flags & 1) == 0) return;
            suppressed.put(entity, new BurnSnapshot(counter, (flags & 1) != 0));
            // Only the two values read by vanilla rendering are masked, for this frame.
            // Neither setFire nor extinguish runs, and no server entity is modified.
            FIRE_COUNTER.setInt(entity, 0);
            entity.getDataManager().set(ENTITY_FLAGS, (byte) (flags & ~1));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot mask ordinary client fire during bluefire render", e);
        }
    }

    void restoreBurnState() {
        try {
            for (Map.Entry<EntityLivingBase, BurnSnapshot> entry : suppressed.entrySet()) {
                EntityLivingBase entity = entry.getKey();
                BurnSnapshot original = entry.getValue();
                FIRE_COUNTER.setInt(entity, original.counter);
                byte flags = entity.getDataManager().get(ENTITY_FLAGS);
                entity.getDataManager().set(ENTITY_FLAGS, (byte) ((flags & ~1) | (original.burning ? 1 : 0)));
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot restore ordinary client fire after bluefire render", e);
        } finally {
            suppressed.clear();
        }
    }

    private static final class BurnSnapshot {
        final int counter;
        final boolean burning;

        BurnSnapshot(int counter, boolean burning) {
            this.counter = counter;
            this.burning = burning;
        }
    }

    static boolean hasBluefire(EntityLivingBase entity) {
        return entity != null && entity.isPotionActive(PotionBluefire.potion)
                && (!(entity instanceof EntityPlayer) || !((EntityPlayer) entity).isSpectator());
    }

    static boolean rendersBluefireFlames(EntityLivingBase entity) {
        // A Maw carries bluefire as a healing status, shown by potion particles.
        // Keep the actual effect (and normal fire masking) separate from flames.
        return hasBluefire(entity) && !(entity instanceof EntityPlaguechangedMaw);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void renderLiving(RenderLivingEvent.Post<?> event) {
        EntityLivingBase entity = event.getEntity();
        if (!rendersBluefireFlames(entity)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || entity.world != mc.world) return;
        try {
            if (OUTLINES.getBoolean(event.getRenderer())) return;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read client outline pass", e);
        }
        if (entity == mc.getRenderViewEntity() && mc.gameSettings.thirdPersonView == 0) return;
        renderEntityFire(entity, event.getX(), event.getY(), event.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void replaceVanillaOverlay(RenderBlockOverlayEvent event) {
        if (event.getOverlayType() != RenderBlockOverlayEvent.OverlayType.FIRE || !hasBluefire(event.getPlayer())) return;
        event.setCanceled(true);
        renderFirstPersonFire();
    }

    /** Vanilla only raises the FIRE overlay event for ordinary burning. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void bluefireOnlyOverlay(RenderHandEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !hasBluefire(mc.player) || mc.player.isBurning()
                || mc.gameSettings.thirdPersonView != 0 || mc.player.isPlayerSleeping()) return;
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        renderFirstPersonFire();
        GlStateManager.popMatrix();
    }

    private static void renderEntityFire(EntityLivingBase entity, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        TextureMap atlas = mc.getTextureMapBlocks();
        TextureAtlasSprite[] textures = { atlas.getAtlasSprite(FIRE_0.toString()), atlas.getAtlasSprite(FIRE_1.toString()) };
        float scale = Math.max(0.05F, entity.width * 1.4F);
        float height = entity.height / scale;
        float base = (float) (entity.posY - entity.getEntityBoundingBox().minY);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.0F, -0.3F + (int) height * 0.02F);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        try {
            BufferBuilder vertices = Tessellator.getInstance().getBuffer();
            vertices.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            appendEntityFire(vertices, height, base, textures);
            Tessellator.getInstance().draw();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    /** The same stacked, narrowing sheets used for the vanilla burning silhouette. */
    static void appendEntityFire(BufferBuilder vertices, float height, float base, TextureAtlasSprite[] textures) {
        float halfWidth = 0.5F;
        float depth = 0.0F;
        int layer = 0;
        while (height > 0.0F && layer < 128) {
            TextureAtlasSprite sprite = textures[layer % 2];
            float left = sprite.getMinU();
            float right = sprite.getMaxU();
            if (layer / 2 % 2 == 0) {
                float swap = right;
                right = left;
                left = swap;
            }
            vertices.pos(halfWidth, -base, depth).tex(right, sprite.getMaxV()).endVertex();
            vertices.pos(-halfWidth, -base, depth).tex(left, sprite.getMaxV()).endVertex();
            vertices.pos(-halfWidth, 1.4F - base, depth).tex(left, sprite.getMinV()).endVertex();
            vertices.pos(halfWidth, 1.4F - base, depth).tex(right, sprite.getMinV()).endVertex();
            height -= 0.45F;
            base -= 0.45F;
            halfWidth *= 0.9F;
            depth += 0.03F;
            layer++;
        }
    }

    private static void renderFirstPersonFire() {
        Minecraft mc = Minecraft.getMinecraft();
        TextureAtlasSprite sprite = mc.getTextureMapBlocks().getAtlasSprite(FIRE_1.toString());
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        GlStateManager.disableLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 0.9F);
        GlStateManager.depthFunc(GL11.GL_ALWAYS);
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        try {
            for (int side = 0; side < 2; side++) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(-(side * 2 - 1) * 0.24F, -0.3F, 0.0F);
                GlStateManager.rotate((side * 2 - 1) * 10.0F, 0.0F, 1.0F, 0.0F);
                BufferBuilder vertices = Tessellator.getInstance().getBuffer();
                vertices.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
                vertices.pos(-0.5D, -0.5D, -0.5D).tex(sprite.getMaxU(), sprite.getMaxV()).endVertex();
                vertices.pos(0.5D, -0.5D, -0.5D).tex(sprite.getMinU(), sprite.getMaxV()).endVertex();
                vertices.pos(0.5D, 0.5D, -0.5D).tex(sprite.getMinU(), sprite.getMinV()).endVertex();
                vertices.pos(-0.5D, 0.5D, -0.5D).tex(sprite.getMaxU(), sprite.getMinV()).endVertex();
                Tessellator.getInstance().draw();
                GlStateManager.popMatrix();
            }
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.depthMask(true);
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            if (lighting) GlStateManager.enableLighting();
        }
    }
}
