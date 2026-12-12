package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.tile.TileEntityFarRealmPortalDiffuser;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A single cyan pulse travels from the focus crystal into the activated tear. */
@SideOnly(Side.CLIENT)
public final class RenderFarRealmPortalDiffuser extends TileEntitySpecialRenderer<TileEntityFarRealmPortalDiffuser> {
    @Override
    public void render(TileEntityFarRealmPortalDiffuser tile, double x, double y, double z,
            float partial, int destroyStage, float alpha) {
        if (tile.getWorld() == null || tile.isInvalid() || destroyStage >= 0) return;
        Vec3d target = tile.getPulseTarget(), source = tile.getPulseOrigin();
        double age = tile.getWorld().getTotalWorldTime() + partial - tile.getPulseStartTime();
        if (target == null || tile.getPulseStartTime() < 0 || age < 0
                || age >= TileEntityFarRealmPortalDiffuser.PULSE_TICKS + 1
                || !(new Vec3d(tile.getPos()).add(0.5D, 0.5D, 0.5D).squareDistanceTo(target) <= 16)) return;
        double progress = Math.min(1, age / TileEntityFarRealmPortalDiffuser.PULSE_TICKS);
        Vec3d block = new Vec3d(tile.getPos());
        Vec3d start = source.subtract(block), end = target.subtract(block);
        FarRealmRenderState before = new FarRealmRenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, z);
            GlStateManager.disableLighting();
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            RenderFarRealmEnergyExtractor.pulse(start, end, progress, 0.105D, 0.48F, 0.26F, 1, 0.15F);
            RenderFarRealmEnergyExtractor.pulse(start, end, progress, 0.038D, 0.24F, 0.68F, 1, 0.9F);
            RenderFarRealmEnergyExtractor.pulse(start, end, progress, 0.012D, 0.72F, 0.98F, 1, 1);
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }
}
