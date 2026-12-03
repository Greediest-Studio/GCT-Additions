package com.shiver.gct_additions.client;

import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.world.biome.ArcanePlagueBiomes;
import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Permanent local atmosphere follows saved plague biomes, independently of the detonation wave. */
@SideOnly(Side.CLIENT)
public final class ArcanePlagueAtmosphere {
    private static final State STATE = new State();
    private static final int[] OFFSETS = {-16, 0, 16};
    private static final int[] WEIGHTS = {1, 2, 1};
    private static boolean registered;

    private ArcanePlagueAtmosphere() {}

    public static void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(new ArcanePlagueAtmosphere());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getRenderViewEntity() == null) { STATE.clear(); return; }
        if (mc.isGamePaused()) return;
        Entity camera = mc.getRenderViewEntity();
        STATE.update(mc.world, camera);
        BlockPos eye = new BlockPos(camera.getPositionEyes(1.0F));
        if (!mc.world.isBlockLoaded(eye) || protectedView(camera, mc.world.getBlockState(eye).getMaterial())) return;
        int count = moteBudget(STATE.strength, mc.gameSettings.particleSetting, mc.world.getTotalWorldTime());
        for (int i = 0; i < count; i++) spawnMote(mc, camera);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void color(EntityViewRenderEvent.FogColors event) {
        Entity camera = event.getEntity();
        if (camera == null) { STATE.clear(); return; }
        STATE.update(camera.world, camera);
        if (protectedView(camera, event.getState().getMaterial())) return;
        float amount = STATE.weight((float) event.getRenderPartialTicks()) * 0.78F;
        if (amount < 0.001F) return;
        event.setRed(blend(event.getRed(), STATE.red, amount));
        event.setGreen(blend(event.getGreen(), STATE.green, amount));
        event.setBlue(blend(event.getBlue(), STATE.blue, amount));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void fog(EntityViewRenderEvent.RenderFogEvent event) {
        Entity camera = event.getEntity();
        if (camera == null || event.getFogMode() < -1 || event.getFogMode() > 0) return;
        STATE.update(camera.world, camera);
        if (protectedView(camera, event.getState().getMaterial())) return;
        float weight = STATE.weight((float) event.getRenderPartialTicks());
        if (weight < 0.001F) return;
        float[] range = fogRange(event.getFarPlaneDistance(), event.getFogMode(), weight,
                GL11.glGetFloat(GL11.GL_FOG_START), GL11.glGetFloat(GL11.GL_FOG_END));
        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        GlStateManager.setFogStart(range[0]);
        GlStateManager.setFogEnd(range[1]);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.getWorld() == STATE.world) STATE.clear();
    }

    static boolean protectedView(Entity camera, Material material) {
        return material.isLiquid() || camera instanceof EntityPlayer && ((EntityPlayer) camera).isSpectator()
                || camera instanceof EntityLivingBase && ((EntityLivingBase) camera).isPotionActive(MobEffects.BLINDNESS);
    }

    /** Blend from the range established by vanilla or a higher-priority fog provider. */
    static float[] fogRange(float farPlane, int mode, float weight, float previousStart, float previousEnd) {
        float far = Math.max(4.0F, farPlane);
        float end = Math.min(far, MathHelper.clamp(far * 0.70F, 48.0F, 112.0F));
        float start = mode == -1 ? 0.0F : Math.min(end * 0.12F, 14.0F);
        float amount = MathHelper.clamp(weight, 0.0F, 1.0F);
        float resultEnd = blend(previousEnd, end, amount);
        float resultStart = blend(previousStart, start, amount);
        return new float[] {Math.min(resultStart, resultEnd - 0.5F), resultEnd};
    }

    static int moteBudget(float strength, int setting, long tick) {
        return setting >= 2 || strength < 0.25F || tick % (setting == 1 ? 8 : 4) != 0 ? 0 : 1;
    }

    private static float blend(float from, float to, float weight) { return from + (to - from) * weight; }

    static Sample sample(World world, BlockPos center) {
        if (world == null || world.provider.getDimension() != WorldWarpedRuin.DIMID) return Sample.EMPTY;
        float strength = 0.0F, red = 0.0F, green = 0.0F, blue = 0.0F;
        for (int zi = 0; zi < OFFSETS.length; zi++) {
            for (int xi = 0; xi < OFFSETS.length; xi++) {
                BlockPos point = center.add(OFFSETS[xi], 0, OFFSETS[zi]);
                // A biome query outside the loaded client view must never request a chunk.
                if (!world.isBlockLoaded(point)) continue;
                Biome biome = world.getBiome(point);
                if (!ArcanePlagueBiomes.isPlagued(biome)) continue;
                float weight = WEIGHTS[xi] * WEIGHTS[zi] / 16.0F;
                float[] color = biomeColor(biome);
                strength += weight;
                red += color[0] * weight;
                green += color[1] * weight;
                blue += color[2] * weight;
            }
        }
        return strength == 0.0F ? Sample.EMPTY : new Sample(strength, red / strength, green / strength, blue / strength);
    }

    private static float[] biomeColor(Biome biome) {
        if (biome == ArcanePlagueBiomes.LOWLANDS) return new float[] {0.12F, 0.26F, 0.43F};
        if (biome == ArcanePlagueBiomes.RIFT) return new float[] {0.13F, 0.28F, 0.50F};
        if (biome == ArcanePlagueBiomes.INCURSION) return new float[] {0.18F, 0.26F, 0.48F};
        return new float[] {0.15F, 0.30F, 0.51F};
    }

    private static void spawnMote(Minecraft mc, Entity camera) {
        World world = mc.world;
        for (int attempt = 0; attempt < 3; attempt++) {
            int x = MathHelper.floor(camera.posX) + world.rand.nextInt(29) - 14;
            int z = MathHelper.floor(camera.posZ) + world.rand.nextInt(29) - 14;
            BlockPos probe = new BlockPos(x, MathHelper.clamp((int) camera.posY, 1, 254), z);
            if (!world.isBlockLoaded(probe) || !ArcanePlagueBiomes.isPlagued(world.getBiome(probe))) continue;
            BlockPos ground = world.getHeight(probe).down();
            if (ground.getY() < 1 || ground.getY() > 251 || Math.abs(ground.getY() - camera.posY) > 12.0D) continue;
            IBlockState support = world.getBlockState(ground);
            if (!support.getMaterial().blocksMovement() || !ArcanePlagueBlocks.isPlagued(support.getBlock())) continue;
            double y = ground.getY() + 1.3D + world.rand.nextDouble() * 1.8D;
            BlockPos air = new BlockPos(x, y, z);
            if (world.getBlockState(air).getMaterial() != Material.AIR) continue;
            mc.effectRenderer.addEffect(new BlueMote(world, x + world.rand.nextDouble(), y,
                    z + world.rand.nextDouble(), 0.10F + world.rand.nextFloat() * 0.05F));
            return;
        }
    }

    static final class Sample {
        static final Sample EMPTY = new Sample(0.0F, 0.15F, 0.30F, 0.51F);
        final float strength, red, green, blue;
        Sample(float strength, float red, float green, float blue) {
            this.strength = strength; this.red = red; this.green = green; this.blue = blue;
        }
    }

    static final class State {
        World world;
        Entity camera;
        long updatedAt = Long.MIN_VALUE;
        float previousStrength, strength;
        float red = 0.15F, green = 0.30F, blue = 0.51F;

        void clear() {
            world = null; camera = null; updatedAt = Long.MIN_VALUE;
            previousStrength = strength = 0.0F;
            red = 0.15F; green = 0.30F; blue = 0.51F;
        }

        void update(World currentWorld, Entity currentCamera) {
            if (currentWorld == null || currentCamera == null || currentCamera.world != currentWorld
                    || currentWorld.provider.getDimension() != WorldWarpedRuin.DIMID) { clear(); return; }
            boolean changed = world != currentWorld || camera != currentCamera;
            if (changed) {
                clear(); world = currentWorld; camera = currentCamera;
            }
            long now = currentWorld.getTotalWorldTime();
            if (updatedAt == now) return;
            updatedAt = now;
            Sample sample = sample(world, new BlockPos(camera.getPositionEyes(1.0F)));
            previousStrength = strength;
            strength = changed ? sample.strength : blend(strength, sample.strength, 0.12F);
            if (changed) previousStrength = strength;
            if (sample.strength > 0.0F) {
                float rate = changed ? 1.0F : 0.12F;
                red = blend(red, sample.red, rate);
                green = blend(green, sample.green, rate);
                blue = blend(blue, sample.blue, rate);
            }
        }

        float weight(float partial) { return blend(previousStrength, strength, MathHelper.clamp(partial, 0.0F, 1.0F)); }
    }

    private static final class BlueMote extends Particle {
        private final float scale;
        BlueMote(World world, double x, double y, double z, float size) {
            super(world, x, y, z);
            motionX = (rand.nextDouble() - 0.5D) * 0.008D;
            motionY = 0.006D + rand.nextDouble() * 0.006D;
            motionZ = (rand.nextDouble() - 0.5D) * 0.008D;
            particleRed = 0.18F; particleGreen = 0.68F; particleBlue = 1.0F;
            particleAlpha = 0.0F;
            particleScale = scale = size;
            particleMaxAge = 50 + rand.nextInt(35);
            setParticleTextureIndex(0);
            canCollide = false;
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            float life = particleAge / (float) particleMaxAge;
            particleAlpha = Math.min(1.0F, particleAge / 8.0F) * (1.0F - life) * 0.65F;
            particleScale = scale * (0.8F + MathHelper.sin(life * (float) Math.PI) * 0.2F);
        }

        @Override
        public int getBrightnessForRender(float partialTick) { return 0x00F000F0; }
    }
}
